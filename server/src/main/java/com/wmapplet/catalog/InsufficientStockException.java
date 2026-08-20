package com.wmapplet.catalog;

import java.util.UUID;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(UUID skuId) {
        super("insufficient stock for sku " + skuId);
    }
}
