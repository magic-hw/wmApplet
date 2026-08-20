package com.wmapplet.payment;

import java.util.UUID;

public record PaymentNotification(String transactionId, UUID orderId, long amountFen) {
}
