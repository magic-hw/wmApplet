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
import org.springframework.beans.factory.annotation.Autowired;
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
    private final OrderRepository repository;
    private final Map<UUID, Withdrawal> withdrawals = new ConcurrentHashMap<>();

    @Autowired
    public MvpController(OrderRepository repository) {
        this.repository = repository;
    }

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
        var order = new OrderRepository.PersistedOrder(orderId, request.merchantId(), goods, request.deliveryFeeFen(), "PENDING_PAYMENT");
        repository.save(order);
        return order.view();
    }

    @PostMapping("/orders/{orderId}/pay")
    public PaymentView pay(@PathVariable UUID orderId) {
        var order = requireOrder(orderId);
        payments.handle(new PaymentNotification("simulated-" + orderId, orderId, order.totalFen()));
        if (repository.recordPayment("simulated-" + orderId, orderId, order.totalFen())) repository.updateStatus(orderId, "PAID");
        return new PaymentView(orderId, "SIMULATED_PAID", "开发环境模拟支付成功；生产环境替换微信支付适配器");
    }

    @GetMapping("/orders/{orderId}")
    public OrderView order(@PathVariable UUID orderId) {
        return requireOrder(orderId).view();
    }

    @PostMapping("/merchant/orders/{orderId}/accept")
    public OrderView accept(@PathVariable UUID orderId) {
        var order = requireOrder(orderId);
        if (!"PAID".equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "order is not paid");
        }
        repository.updateStatus(orderId, "DISPATCHING");
        return requireOrder(orderId).view();
    }

    @PostMapping("/rider/orders/{orderId}/claim")
    public OrderView claim(@PathVariable UUID orderId) {
        requireOrder(orderId);
        repository.updateStatus(orderId, "DELIVERING");
        return requireOrder(orderId).view();
    }

    @PostMapping("/rider/orders/{orderId}/complete")
    public OrderView complete(@PathVariable UUID orderId) {
        requireOrder(orderId);
        repository.updateStatus(orderId, "COMPLETED");
        return requireOrder(orderId).view();
    }

    @GetMapping("/operations/dashboard")
    public DashboardView dashboard() {
        return new DashboardView(repository.totalOrders(), repository.completedOrders(), repository.completedRevenueFen(), repository.paymentNotifications());
    }

    @PostMapping("/rider/withdrawals")
    public WithdrawalView requestWithdrawal(@RequestBody WithdrawalRequest request) {
        if (request.amountFen() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be positive");
        UUID id = UUID.randomUUID();
        var withdrawal = new Withdrawal(id, request.riderId(), request.amountFen(), "SUBMITTED");
        withdrawals.put(id, withdrawal);
        return withdrawal.view();
    }

    @GetMapping("/operations/withdrawals")
    public List<WithdrawalView> withdrawals() {
        return withdrawals.values().stream().map(Withdrawal::view).toList();
    }

    @PostMapping("/operations/withdrawals/{withdrawalId}/approve")
    public WithdrawalView approveWithdrawal(@PathVariable UUID withdrawalId) {
        Withdrawal withdrawal = withdrawals.get(withdrawalId);
        if (withdrawal == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "withdrawal not found");
        if (!"SUBMITTED".equals(withdrawal.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "withdrawal already processed");
        var approved = withdrawal.withStatus("PAID_SIMULATED");
        withdrawals.put(withdrawalId, approved);
        return approved.view();
    }

    private OrderRepository.PersistedOrder requireOrder(UUID orderId) {
        var order = repository.find(orderId).orElse(null);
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
    public record WithdrawalRequest(UUID riderId, long amountFen) {}
    public record WithdrawalView(UUID withdrawalId, UUID riderId, long amountFen, String status) {}

    private record Withdrawal(UUID withdrawalId, UUID riderId, long amountFen, String status) {
        Withdrawal withStatus(String next) { return new Withdrawal(withdrawalId, riderId, amountFen, next); }
        WithdrawalView view() { return new WithdrawalView(withdrawalId, riderId, amountFen, status); }
    }

}
