package com.wmapplet.identity;

import java.util.UUID;

public record CurrentActor(UUID userId, Role role, UUID merchantId) {

    public boolean ownsMerchant(UUID requestedMerchantId) {
        return role == Role.PLATFORM_ADMIN
                || (merchantId != null && merchantId.equals(requestedMerchantId));
    }
}
