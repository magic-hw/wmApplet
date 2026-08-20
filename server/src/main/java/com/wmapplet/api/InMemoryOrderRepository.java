package com.wmapplet.api;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("in-memory")
public class InMemoryOrderRepository implements OrderRepository {
    private final Map<UUID, PersistedOrder> orders = new ConcurrentHashMap<>();
    private final Map<String, PaymentKey> payments = new ConcurrentHashMap<>();
    private final AtomicInteger paymentCount = new AtomicInteger();
    public void save(PersistedOrder order) { orders.put(order.orderId(), order); }
    public Optional<PersistedOrder> find(UUID id) { return Optional.ofNullable(orders.get(id)); }
    public void updateStatus(UUID id, String status) { orders.computeIfPresent(id, (k, v) -> new PersistedOrder(v.orderId(), v.merchantId(), v.goodsFen(), v.deliveryFeeFen(), status)); }
    public boolean recordPayment(String tx, UUID id, long amount) { if (payments.putIfAbsent(tx, new PaymentKey(id, amount)) == null) { paymentCount.incrementAndGet(); return true; } return false; }
    public long totalOrders() { return orders.size(); }
    public long completedOrders() { return orders.values().stream().filter(o -> "COMPLETED".equals(o.status())).count(); }
    public long completedRevenueFen() { return orders.values().stream().filter(o -> "COMPLETED".equals(o.status())).mapToLong(PersistedOrder::totalFen).sum(); }
    public int paymentNotifications() { return paymentCount.get(); }
    private record PaymentKey(UUID orderId, long amount) {}
}
