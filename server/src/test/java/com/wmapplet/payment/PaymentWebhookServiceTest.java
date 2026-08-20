package com.wmapplet.payment;

import static org.assertj.core.api.Assertions.assertThat;

import com.wmapplet.ordering.OrderService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentWebhookServiceTest {

    @Test
    void duplicateTransactionIsProcessedOnce() {
        var orders = new OrderService();
        UUID orderId = orders.createDemoOrder();
        var webhook = new PaymentWebhookService(orders);
        var notification = new PaymentNotification("wx-tx-1", orderId, 1000L);

        webhook.handle(notification);
        webhook.handle(notification);

        assertThat(orders.paymentConfirmations(orderId)).isEqualTo(1);
        assertThat(webhook.processedNotifications()).isEqualTo(1);
    }
}
