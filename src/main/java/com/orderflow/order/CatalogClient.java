package com.orderflow.order;

import java.util.Optional;

public interface CatalogClient {

    /** Returns the product, or empty if the catalog says it does not exist. */
    Optional<CatalogProduct> findProduct(Long id);
}
