package com.wmapplet.ordering;

public class OrderService {

    public void create(CreateOrderCommand command) {
        boolean containsAnotherMerchant = command.lines().stream()
                .map(OrderLine::merchantId)
                .anyMatch(merchantId -> !command.merchantId().equals(merchantId));
        if (containsAnotherMerchant) {
            throw new CrossMerchantOrderException();
        }
    }
}
