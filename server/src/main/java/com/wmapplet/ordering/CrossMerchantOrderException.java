package com.wmapplet.ordering;

public class CrossMerchantOrderException extends RuntimeException {
    public CrossMerchantOrderException() {
        super("an order can contain items from only one merchant");
    }
}
