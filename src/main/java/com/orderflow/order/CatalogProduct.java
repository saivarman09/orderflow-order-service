package com.orderflow.order;

import java.math.BigDecimal;

/** The product shape returned by catalog-service. */
public record CatalogProduct(
        Long id,
        String sku,
        String name,
        String brand,
        String category,
        BigDecimal price,
        int stock,
        String imageUrl) {
}
