package com.orderflow.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class OrderControllerTest {

    /** A fake catalog, so these tests never need the real catalog service. */
    @TestConfiguration
    static class FakeCatalogConfig {
        @Bean
        @Primary
        CatalogClient fakeCatalog() {
            return id -> {
                if (id == 500L) {
                    throw new CatalogUnavailableException("catalog down", null);
                }
                if (id == 1L) {
                    return Optional.of(new CatalogProduct(1L, "DELL-XPS13", "XPS 13 Laptop", "Dell",
                            "Laptops", new BigDecimal("999.00"), 5, null));
                }
                if (id == 2L) {
                    return Optional.of(new CatalogProduct(2L, "LOGI-MXM3S", "MX Master 3S Mouse", "Logitech",
                            "Mice", new BigDecimal("99.00"), 50, null));
                }
                return Optional.empty();
            };
        }
    }

    @Autowired
    private OrderController controller;

    private OrderResponse placeOrder(CreateOrderRequest.Item... items) {
        return controller.create(new CreateOrderRequest("Maya Patel", List.of(items)));
    }

    private int statusOf(Runnable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action::run);
        return ex.getStatusCode().value();
    }

    @Test
    void createsPendingOrderWithCorrectTotal() {
        OrderResponse order = placeOrder(new CreateOrderRequest.Item(1L, 1), new CreateOrderRequest.Item(2L, 2));
        assertThat(order.id()).isNotNull();
        assertThat(order.status()).isEqualTo("PENDING");
        assertThat(order.total()).isEqualByComparingTo("1197.00");
        assertThat(order.items()).hasSize(2);
    }

    @Test
    void unknownProductIsBadRequest() {
        assertThat(statusOf(() -> placeOrder(new CreateOrderRequest.Item(99L, 1)))).isEqualTo(400);
    }

    @Test
    void notEnoughStockIsConflict() {
        assertThat(statusOf(() -> placeOrder(new CreateOrderRequest.Item(1L, 6)))).isEqualTo(409);
    }

    @Test
    void catalogOutageIsServiceUnavailable() {
        assertThat(statusOf(() -> placeOrder(new CreateOrderRequest.Item(500L, 1)))).isEqualTo(503);
    }

    @Test
    void readsBackCreatedOrder() {
        OrderResponse created = placeOrder(new CreateOrderRequest.Item(2L, 3));
        OrderResponse found = controller.get(created.id());
        assertThat(found.customerName()).isEqualTo("Maya Patel");
        assertThat(found.total()).isEqualByComparingTo("297.00");
        assertThat(controller.list()).extracting(OrderResponse::id).contains(created.id());
    }

    @Test
    void unknownOrderIsNotFound() {
        assertThat(statusOf(() -> controller.get(999_999L))).isEqualTo(404);
    }
}
