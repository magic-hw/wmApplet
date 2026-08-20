package com.wmapplet.api;

import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Profile("docker")
public class JdbcOrderRepository implements OrderRepository {
    private final JdbcTemplate jdbc;
    public JdbcOrderRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void save(PersistedOrder o) { jdbc.update("INSERT INTO orders(id,merchant_id,goods_amount_fen,delivery_fee_fen,status) VALUES(?,?,?,?,?)", o.orderId().toString(), o.merchantId().toString(), o.goodsFen(), o.deliveryFeeFen(), o.status()); }
    public Optional<PersistedOrder> find(UUID id) { return jdbc.query("SELECT id,merchant_id,goods_amount_fen,delivery_fee_fen,status FROM orders WHERE id=?", rs -> rs.next() ? Optional.of(new PersistedOrder(UUID.fromString(rs.getString(1)), UUID.fromString(rs.getString(2)), rs.getLong(3), rs.getLong(4), rs.getString(5))) : Optional.empty(), id.toString()); }
    public void updateStatus(UUID id, String status) { jdbc.update("UPDATE orders SET status=? WHERE id=?", status, id.toString()); }
    public boolean recordPayment(String tx, UUID id, long amount) { return jdbc.update("INSERT IGNORE INTO payment_notifications(transaction_id,order_id,amount_fen) VALUES(?,?,?)", tx, id.toString(), amount) == 1; }
    public long totalOrders() { return count("SELECT COUNT(*) FROM orders"); }
    public long completedOrders() { return count("SELECT COUNT(*) FROM orders WHERE status='COMPLETED'"); }
    public long completedRevenueFen() { return jdbc.queryForObject("SELECT COALESCE(SUM(goods_amount_fen+delivery_fee_fen),0) FROM orders WHERE status='COMPLETED'", Long.class); }
    public int paymentNotifications() { return count("SELECT COUNT(*) FROM payment_notifications").intValue(); }
    private Long count(String sql) { return jdbc.queryForObject(sql, Long.class); }
}
