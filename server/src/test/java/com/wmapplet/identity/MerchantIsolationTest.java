package com.wmapplet.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MerchantIsolationTest {

    private static final UUID MERCHANT_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MERCHANT_B = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void merchantCannotAccessAnotherMerchantResource() {
        var merchantActor = new CurrentActor(UUID.randomUUID(), Role.MERCHANT_ADMIN, MERCHANT_A);

        assertThat(merchantActor.ownsMerchant(MERCHANT_B)).isFalse();
    }

    @Test
    void platformAdminCanAccessAnyMerchantResource() {
        var platformActor = new CurrentActor(UUID.randomUUID(), Role.PLATFORM_ADMIN, null);

        assertThat(platformActor.ownsMerchant(MERCHANT_B)).isTrue();
    }

    @Test
    void riderCannotAccessMerchantResource() {
        var riderActor = new CurrentActor(UUID.randomUUID(), Role.RIDER, null);

        assertThat(riderActor.ownsMerchant(MERCHANT_A)).isFalse();
    }
}
