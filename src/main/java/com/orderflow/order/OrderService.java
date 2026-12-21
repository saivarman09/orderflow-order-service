package com.orderflow.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final CatalogClient catalog;

    public OrderService(OrderRepository repository, CatalogClient catalog) {
        this.repository = repository;
        this.catalog = catalog;
    }

    // No database transaction is held open while we call the catalog over HTTP.
    public OrderResponse create(CreateOrderRequest request) {
        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CreateOrderRequest.Item line : request.items()) {
            CatalogProduct product = lookup(line.productId());
            if (product.stock() < line.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough stock for " + product.sku());
            }
            // Copy name and price now, so later catalog changes do not rewrite old orders.
            items.add(new OrderItem(product.id(), product.sku(), product.name(), product.price(), line.quantity()));
            total = total.add(product.price().multiply(BigDecimal.valueOf(line.quantity())));
        }
        CustomerOrder order = new CustomerOrder(request.customerName(), "PENDING", total,
                LocalDateTime.now(ZoneOffset.UTC), items);
        return OrderResponse.from(repository.save(order));
    }

    public List<OrderResponse> list() {
        return repository.findAllByOrderByIdDesc().stream().map(OrderResponse::from).toList();
    }

    public OrderResponse get(Long id) {
        return repository.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private CatalogProduct lookup(Long productId) {
        try {
            return catalog.findProduct(productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product " + productId));
        } catch (CatalogUnavailableException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog service is unavailable");
        }
    }
}
