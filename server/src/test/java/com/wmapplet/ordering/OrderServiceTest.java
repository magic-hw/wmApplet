package com.wmapplet.ordering;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderServiceTest {

    @Test
    void rejectsLinesFromAnotherMerchant() {
        UUID merchantA = UUID.randomUUID();
        var command = new CreateOrderCommand(
                merchantA,
                List.of(
                        new OrderLine(merchantA, UUID.randomUUID(), 1),
                        new OrderLine(UUID.randomUUID(), UUID.randomUUID(), 1)),
                FulfillmentType.DELIVERY);

        assertThatThrownBy(() -> new OrderService().create(command))
                .isInstanceOf(CrossMerchantOrderException.class);
    }
}
