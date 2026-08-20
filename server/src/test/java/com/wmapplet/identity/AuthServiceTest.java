package com.wmapplet.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AuthServiceTest {
    @Test
    void merchantCanLoginWithPassword() {
        var auth = new AuthService();
        auth.register("shop-admin", "correct-password", Role.MERCHANT_ADMIN, java.util.UUID.randomUUID());

        var result = auth.login("shop-admin", "correct-password");

        assertThat(result.token()).isNotBlank();
        assertThat(result.actor().role()).isEqualTo(Role.MERCHANT_ADMIN);
    }

    @Test
    void wrongPasswordIsRejected() {
        var auth = new AuthService();
        auth.register("shop-admin", "correct-password", Role.MERCHANT_ADMIN, java.util.UUID.randomUUID());

        assertThat(auth.login("shop-admin", "wrong-password")).isNull();
    }
}
