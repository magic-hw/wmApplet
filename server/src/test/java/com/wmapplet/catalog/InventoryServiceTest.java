package com.wmapplet.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class InventoryServiceTest {

    @Test
    void releaseRestoresReservedStock() {
        var inventory = new InventoryService();
        var skuId = UUID.randomUUID();
        var reservationId = UUID.randomUUID();
        inventory.register(skuId, 10);

        inventory.reserve(skuId, 2, reservationId);
        inventory.release(reservationId);

        assertThat(inventory.available(skuId)).isEqualTo(10);
    }
}
