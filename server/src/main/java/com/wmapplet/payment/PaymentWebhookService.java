package com.wmapplet.payment;

import com.wmapplet.ordering.OrderService;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PaymentWebhookService {

    private final OrderService orders;
    private final Set<String> handledTransactions = ConcurrentHashMap.newKeySet();

    public PaymentWebhookService(OrderService orders) {
        this.orders = orders;
    }

    public void handle(PaymentNotification notification) {
        if (handledTransactions.add(notification.transactionId())) {
            orders.markPaid(notification.orderId());
        }
    }

    public int processedNotifications() {
        return handledTransactions.size();
    }
}
