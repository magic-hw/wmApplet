package com.wmapplet.api;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {
    void save(PersistedOrder order);
    Optional<PersistedOrder> find(UUID orderId);
    void updateStatus(UUID orderId, String status);
    boolean recordPayment(String transactionId, UUID orderId, long amountFen);
    long totalOrders();
    long completedOrders();
    long completedRevenueFen();
    int paymentNotifications();

    record PersistedOrder(UUID orderId, UUID merchantId, long goodsFen, long deliveryFeeFen, String status) {
        long totalFen() { return goodsFen + deliveryFeeFen; }
        MvpController.OrderView view() { return new MvpController.OrderView(orderId, merchantId, goodsFen, deliveryFeeFen, totalFen(), status); }
    }
}
