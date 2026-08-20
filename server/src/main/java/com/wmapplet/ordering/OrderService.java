package com.wmapplet.ordering;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class OrderService {

    private final Map<UUID, Integer> paymentConfirmations = new ConcurrentHashMap<>();

    public void create(CreateOrderCommand command) {
        boolean containsAnotherMerchant = command.lines().stream()
                .map(OrderLine::merchantId)
                .anyMatch(merchantId -> !command.merchantId().equals(merchantId));
        if (containsAnotherMerchant) {
            throw new CrossMerchantOrderException();
        }
    }

    public UUID createDemoOrder() {
        UUID orderId = UUID.randomUUID();
        paymentConfirmations.put(orderId, 0);
        return orderId;
    }

    public void markPaid(UUID orderId) {
        paymentConfirmations.compute(orderId, (id, confirmations) -> confirmations == null ? 1 : confirmations + 1);
    }

    public int paymentConfirmations(UUID orderId) {
        return paymentConfirmations.getOrDefault(orderId, 0);
    }
}
