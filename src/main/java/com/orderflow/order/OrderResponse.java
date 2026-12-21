package com.orderflow.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerName,
        String status,
        BigDecimal total,
        LocalDateTime createdAt,
        List<Item> items) {

    public record Item(Long productId, String sku, String name, BigDecimal unitPrice, int quantity) {
    }

    static OrderResponse from(CustomerOrder o) {
        return new OrderResponse(o.getId(), o.getCustomerName(), o.getStatus(), o.getTotal(), o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new Item(i.getProductId(), i.getSku(), i.getName(), i.getUnitPrice(), i.getQuantity()))
                        .toList());
    }
}
