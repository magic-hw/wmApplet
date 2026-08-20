package com.wmapplet.ordering;

import java.util.UUID;

public record OrderLine(UUID merchantId, UUID skuId, int quantity) {
    public OrderLine {
        if (quantity <= 0) {
            throw new IllegalArgumentException("order quantity must be positive");
        }
    }
}
