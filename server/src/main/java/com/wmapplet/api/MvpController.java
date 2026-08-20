package com.wmapplet.api;

import com.wmapplet.ordering.CreateOrderCommand;
import com.wmapplet.ordering.FulfillmentType;
import com.wmapplet.ordering.OrderLine;
import com.wmapplet.ordering.OrderService;
import com.wmapplet.payment.PaymentNotification;
import com.wmapplet.payment.PaymentWebhookService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class MvpController {

    private static final UUID DEMO_MERCHANT = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private final OrderService orders = new OrderService();
    private final PaymentWebhookService payments = new PaymentWebhookService(orders);
    private final Map<UUID, DemoOrder> orderStore = new ConcurrentHashMap<>();

    @GetMapping("/catalog/merchants")
    public List<MerchantView> merchants() {
        return List.of(new MerchantView(DEMO_MERCHANT, "示例好味道", "营业中", 500L));
    }

    @GetMapping("/catalog/merchants/{merchantId}/products")
    public List<ProductView> products(@PathVariable UUID merchantId) {
        if (!DEMO_MERCHANT.equals(merchantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "merchant not found");
        }
        return List.of(
                new ProductView(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"), "招牌牛肉饭", 2800L, 50),
                new ProductView(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "冰柠檬茶", 800L, 100));
    }

    @PostMapping("/orders")
    public OrderView createOrder(@RequestBody CreateOrderRequest request) {
        var lines = request.lines().stream()
                .map(line -> new OrderLine(request.merchantId(), line.skuId(), line.quantity()))
                .toList();
        orders.create(new CreateOrderCommand(request.merchantId(), lines, request.fulfillmentType()));
        UUID orderId = orders.createDemoOrder();
        long goods = request.lines().stream().mapToLong(line -> line.unitPriceFen() * line.quantity()).sum();
        var order = new DemoOrder(orderId, request.merchantId(), goods, request.deliveryFeeFen(), "PENDING_PAYMENT");
        orderStore.put(orderId, order);
        return order.view();
    }

    @PostMapping("/orders/{orderId}/pay")
    public PaymentView pay(@PathVariable UUID orderId) {
        DemoOrder order = requireOrder(orderId);
        payments.handle(new PaymentNotification("simulated-" + orderId, orderId, order.totalFen()));
        orderStore.computeIfPresent(orderId, (id, old) -> old.withStatus("PAID"));
        return new PaymentView(orderId, "SIMULATED_PAID", "开发环境模拟支付成功；生产环境替换微信支付适配器");
    }

    @GetMapping("/orders/{orderId}")
    public OrderView order(@PathVariable UUID orderId) {
        return requireOrder(orderId).view();
    }

    @PostMapping("/merchant/orders/{orderId}/accept")
    public OrderView accept(@PathVariable UUID orderId) {
        DemoOrder order = requireOrder(orderId);
        if (!"PAID".equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "order is not paid");
        }
        orderStore.computeIfPresent(orderId, (id, old) -> old.withStatus("DISPATCHING"));
        return orderStore.get(orderId).view();
    }

    @PostMapping("/rider/orders/{orderId}/claim")
    public OrderView claim(@PathVariable UUID orderId) {
        requireOrder(orderId);
        orderStore.computeIfPresent(orderId, (id, old) -> old.withStatus("DELIVERING"));
        return orderStore.get(orderId).view();
    }

    @PostMapping("/rider/orders/{orderId}/complete")
    public OrderView complete(@PathVariable UUID orderId) {
        requireOrder(orderId);
        orderStore.computeIfPresent(orderId, (id, old) -> old.withStatus("COMPLETED"));
        return orderStore.get(orderId).view();
    }

    @GetMapping("/operations/dashboard")
    public DashboardView dashboard() {
        long completed = orderStore.values().stream().filter(order -> "COMPLETED".equals(order.status())).count();
        long revenue = orderStore.values().stream().filter(order -> "COMPLETED".equals(order.status()))
                .mapToLong(DemoOrder::totalFen).sum();
        return new DashboardView(orderStore.size(), completed, revenue, payments.processedNotifications());
    }

    private DemoOrder requireOrder(UUID orderId) {
        DemoOrder order = orderStore.get(orderId);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "order not found");
        }
        return order;
    }

    public record MerchantView(UUID id, String name, String businessStatus, long deliveryFeeFen) {}
    public record ProductView(UUID skuId, String name, long unitPriceFen, int stock) {}
    public record LineRequest(UUID skuId, int quantity, long unitPriceFen) {}
    public record CreateOrderRequest(UUID merchantId, List<LineRequest> lines, FulfillmentType fulfillmentType,
                                     long deliveryFeeFen) {}
    public record OrderView(UUID orderId, UUID merchantId, long goodsAmountFen, long deliveryFeeFen,
                            long totalFen, String status) {}
    public record PaymentView(UUID orderId, String status, String message) {}
    public record DashboardView(long totalOrders, long completedOrders, long completedRevenueFen,
                                int paymentNotifications) {}

    private record DemoOrder(UUID orderId, UUID merchantId, long goodsFen, long deliveryFeeFen, String status) {
        long totalFen() { return goodsFen + deliveryFeeFen; }
        DemoOrder withStatus(String next) { return new DemoOrder(orderId, merchantId, goodsFen, deliveryFeeFen, next); }
        OrderView view() { return new OrderView(orderId, merchantId, goodsFen, deliveryFeeFen, totalFen(), status); }
    }
}
