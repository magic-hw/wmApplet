# 多商家微信点单平台 MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 交付可本地运行的单城市多商家交易闭环：单店点单、模拟支付、商家接单、骑手配送、账本和提现审核。

**Architecture:** Java 21 + Spring Boot 模块化单体，MySQL 保存交易，Redis 用于库存锁和配送竞争；React 提供两个后台，UniApp 提供消费者与骑手小程序。真实微信支付只实现为可替换的适配器，开发环境使用模拟实现。

**Tech Stack:** Java 21, Spring Boot, Spring Security, MyBatis-Flex, MySQL 8, Redis 7, RabbitMQ, React, TypeScript, Vite, UniApp, Docker Compose, JUnit 5, Testcontainers.

## Global Constraints

- 一笔订单的所有商品必须属于一个 `merchantId`。
- 金额以 `long` 分存储，订单支付成功时固化佣金、配送费和骑手收入快照。
- 商家端的 `merchantId` 从 JWT 认证上下文提取；禁止信任 URL 或 JSON 中的租户 ID。
- 支付和转账回调按外部交易号幂等、记录原始通知并验签。
- 库存下单预占、15 分钟未支付释放；状态机非法跃迁返回 HTTP 409。

---

### Task 1: 初始化后端与本地运行环境

**Files:** Create `server/pom.xml`, `server/src/main/java/com/wmapplet/Application.java`, `server/src/main/resources/application.yml`, `deploy/docker-compose.yml`, `.env.example`, `README.md`.

- [ ] 写失败测试：
```java
@SpringBootTest class ApplicationTest { @Test void contextLoads() {} }
```
- [ ] 运行 `mvn -f server/pom.xml test`，预期因项目不存在失败。
- [ ] 创建 Spring Boot 工程，并在 Compose 中启动 MySQL、Redis、RabbitMQ。
- [ ] 再运行同一命令，预期通过；提交 `build: initialize platform services`。

### Task 2: 认证、角色和多商家隔离

**Files:** Create `server/.../identity/SecurityConfig.java`, `CurrentActor.java`, `AuthController.java`, `MerchantIsolationTest.java`.

**Produces:** `CurrentActor(UUID userId, Role role, UUID merchantId)`；`POST /api/v1/auth/login`。

- [ ] 写失败测试：`assertThat(actorA.ownsMerchant(merchantB)).isFalse()`。
- [ ] 运行 `mvn -f server/pom.xml -Dtest=MerchantIsolationTest test`，预期失败。
- [ ] 实现 `ownsMerchant`：平台管理员返回真，商家角色仅匹配上下文中的商家 ID。
- [ ] 运行测试并提交 `feat: add role based merchant isolation`。

### Task 3: 商品和库存预占

**Files:** Create `catalog/ProductService.java`, `catalog/InventoryService.java`, `db/migration/V001__catalog.sql`, `InventoryServiceTest.java`.

**Produces:** `reserve(skuId, quantity, reservationId)`, `confirm(reservationId)`, `release(reservationId)`。

- [ ] 写失败测试：预占 2 件后释放，`available(skuId)` 回到 10。
- [ ] 运行 `mvn -f server/pom.xml -Dtest=InventoryServiceTest test`，预期失败。
- [ ] 用条件 SQL `available >= quantity` 原子扣减，并持久化 15 分钟过期预占记录。
- [ ] 运行测试并提交 `feat: add catalog and inventory reservations`。

### Task 4: 单店订单和费用快照

**Files:** Create `ordering/OrderService.java`, `OrderStatus.java`, `db/migration/V002__orders.sql`, `OrderServiceTest.java`.

**Produces:** `CreateOrderCommand` 和 `OrderSnapshot(goodsAmountFen, deliveryFeeFen, riderIncomeFen, commissionRateBps)`。

- [ ] 写失败测试：含两个 `merchantId` 的购物车抛出 `CrossMerchantOrderException`。
- [ ] 运行订单测试，预期失败。
- [ ] 创建订单时验证单店、锁库存、读取商家费率并写入订单快照。
- [ ] 运行 `mvn -f server/pom.xml -Dtest=OrderServiceTest test` 并提交。

### Task 5: 支付端口和模拟支付回调

**Files:** Create `payment/PaymentGateway.java`, `SimulatedPaymentGateway.java`, `PaymentWebhookService.java`, `PaymentWebhookServiceTest.java`.

**Produces:** `PaymentInstruction createPayment(orderId)` 和 `handle(PaymentNotification)`。

- [ ] 写失败测试：同一 `transactionId` 通知两次，支付事件数等于 1。
- [ ] 实现通知审计表和 `@Transactional` 幂等处理：记通知、支付订单、确认库存。
- [ ] 运行 `mvn -f server/pom.xml -Dtest=PaymentWebhookServiceTest test` 并提交。

### Task 6: 商家接单、配送单和调度

**Files:** Create `delivery/DeliveryService.java`, `DispatchService.java`, `DeliveryStatus.java`, `DispatchServiceTest.java`.

**Produces:** `merchantAccept(orderId)`, `dispatch(deliveryId)`, `claim(deliveryId, riderId)`, `reassign(deliveryId, riderId, operatorId)`。

- [ ] 写失败测试：并发抢同一配送单，只有一个结果成功。
- [ ] 商家接配送订单时创建配送单；自动派单超时设为抢单；抢单用 `UPDATE ... WHERE status='OPEN'`。
- [ ] 运行 `mvn -f server/pom.xml -Dtest=DispatchServiceTest test` 并提交。

### Task 7: 完成配送、不可变账本和提现

**Files:** Create `ledger/LedgerService.java`, `WithdrawalService.java`, `PayoutGateway.java`, `LedgerServiceTest.java`, `WithdrawalServiceTest.java`.

**Produces:** `completeDelivery(deliveryId, riderId)`, `request(riderId, amountFen)`, `approve(requestId, operatorId)`, `handlePayoutNotification(transferId)`。

- [ ] 写失败测试：配送完成两次，骑手收入仅增加一次；审核后状态是 `TRANSFERRING` 而非 `PAID`。
- [ ] 完成配送时仅从订单快照生成商家应收、平台佣金、骑手应收三种不可变分录。
- [ ] 通过转账成功回调将提现标为 `PAID`；失败可安全重试。
- [ ] 运行两个测试并提交 `feat: add ledger and audited withdrawals`。

### Task 8: 运营 API、商家后台和平台后台

**Files:** Create `operations/OnboardingService.java`, `OperationsDashboardController.java`, `merchant-admin/src/App.tsx`, `platform-admin/src/App.tsx`.

- [ ] 写失败测试：审核申请后申请人的 `UserStatus` 为 `ACTIVE`；管理端 API 客户端遇到 403 抛错。
- [ ] 实现商家/骑手申请审核、商家佣金配置、订单改派、提现审核、日 GMV 和骑手收入聚合 API。
- [ ] 创建 React/Vite 工程，分别实现商家商品/订单/费用配置与平台审核/改派/提现/看板页面。
- [ ] 运行 `mvn -f server/pom.xml test` 及两个管理端 `npm test`，提交。

### Task 9: 消费者和骑手小程序

**Files:** Create `consumer-miniapp/src/pages/index/index.vue`, `checkout/index.vue`, `rider-miniapp/src/pages/orders/index.vue`, `withdrawals/index.vue`.

- [ ] 写失败测试：购物车仅序列化一个 `merchantId` 和 SKU 数量。
- [ ] 实现消费者浏览、单店结算、模拟支付调用、订单状态；实现骑手在线、接单、取货/送达、收入和提现页面。
- [ ] 运行两个小程序 `npm test` 并提交 `feat: add consumer and rider miniapps`。

### Task 10: 端到端验证与生产接入文档

**Files:** Create `server/.../e2e/OrderingLifecycleTest.java`, `server/.../db/seed/V900__demo_data.sql`, `docs/runbook/local-demo.md`, `docs/runbook/wechat-payment-production.md`.

- [ ] 写闭环测试：创建并支付订单 → 商家接单 → 派单/送达 → 提现审核 → 转账回调后为 `PAID`。
- [ ] 完成演示账号、Docker 启动说明、真实微信支付平台收付通/商家转账环境变量说明。
- [ ] 运行 `mvn -f server/pom.xml test` 及全部前端测试，预期通过；提交 `docs: add MVP demo runbook`。

## Self-Review

- 规格覆盖：任务 2–7 覆盖认证、商家隔离、库存、订单、支付、配送、账本和提现；任务 8–9 覆盖四端；任务 10 覆盖验收与部署。
- 一致性：订单费用快照由任务 4 创建，任务 7 只消费该快照；骑手收入只在配送完成时产生，提现只在转账回调后完成。
