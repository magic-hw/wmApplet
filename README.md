# wmApplet 多商家点单平台

单城市、多商家、平台骑手配送的微信点单 MVP。后端使用 Java 21 + Spring Boot；目前已提供可本地联调的模拟支付，生产微信支付平台收付通和骑手商家转账通过适配器配置接入。

## 当前可运行能力

- 商家目录和商品展示
- 单店下单、配送费计算字段、库存领域预占/释放
- 模拟支付和重复支付通知幂等处理
- 商家接单、骑手接单、配送完成状态流转
- 平台经营看板 API
- 商家管理端、平台管理端 React/Vite 工程
- 消费者、骑手微信小程序工程

## 启动后端

```powershell
mvn -f server/pom.xml test
mvn -f server/pom.xml spring-boot:run
```

默认本地使用 H2 内存数据库；Docker/生产使用 MySQL，并由 `schema.sql` 自动建表。MySQL Repository 会持久化订单和支付通知，H2 只用于本地快速联调。

演示账号：`demo-platform`、`demo-merchant`、`demo-rider`，统一密码 `demo123456`。登录接口为 `POST /api/v1/auth/login`，返回的 token 通过 `Authorization: Bearer <token>` 访问受保护接口。

```powershell
mvn -f server/pom.xml package -DskipTests
docker compose -f deploy/docker-compose.yml up -d --build
```

API 默认地址为 `http://localhost:8080`，可访问 `GET /actuator/health`。订单在 Docker MySQL 中持久化，重启应用不会丢失。

示例流程：

```powershell
$body = '{"merchantId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","fulfillmentType":"DELIVERY","deliveryFeeFen":500,"lines":[{"skuId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb","quantity":1,"unitPriceFen":2800}]}'
$order = Invoke-RestMethod http://localhost:8080/api/v1/orders -Method Post -ContentType application/json -Body $body
Invoke-RestMethod "http://localhost:8080/api/v1/orders/$($order.orderId)/pay" -Method Post
Invoke-RestMethod "http://localhost:8080/api/v1/merchant/orders/$($order.orderId)/accept" -Method Post
Invoke-RestMethod "http://localhost:8080/api/v1/rider/orders/$($order.orderId)/claim" -Method Post
Invoke-RestMethod "http://localhost:8080/api/v1/rider/orders/$($order.orderId)/complete" -Method Post
```

## 管理端

```powershell
npm install --prefix merchant-admin
npm run dev --prefix merchant-admin
npm install --prefix platform-admin
npm run dev --prefix platform-admin
```

## 小程序

用微信开发者工具分别打开 `consumer-miniapp` 和 `rider-miniapp`，将 API 合法域名配置为部署后的 HTTPS 地址。当前开发支付按钮调用模拟支付；上线前必须配置微信支付平台收付通、二级商户进件、证书和公网 HTTPS 回调。

## 生产支付配置

不要把商户私钥、APIv3 密钥或平台证书提交到仓库。通过部署环境注入 `.env.example` 中的变量，并在支付适配器中完成微信签名验签、JSAPI 下单、退款、商家转账和回调幂等。
