INSERT IGNORE INTO merchants(id,name,business_status,delivery_fee_fen,commission_rate_bps)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa','示例好味道','OPEN',500,500);
INSERT IGNORE INTO products(sku_id,merchant_id,name,unit_price_fen,stock)
VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb','aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa','招牌牛肉饭',2800,50),
       ('cccccccc-cccc-cccc-cccc-cccccccccccc','aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa','冰柠檬茶',800,100);
