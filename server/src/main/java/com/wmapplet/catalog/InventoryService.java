package com.wmapplet.catalog;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Domain inventory service. Persistence and distributed locks are added by the infrastructure adapter;
 * this class keeps the reservation rules explicit and testable.
 */
public class InventoryService {

    private final Map<UUID, Integer> availableBySku = new HashMap<>();
    private final Map<UUID, Reservation> reservations = new HashMap<>();

    public void register(UUID skuId, int available) {
        if (available < 0) {
            throw new IllegalArgumentException("available stock cannot be negative");
        }
        availableBySku.put(skuId, available);
    }

    public void reserve(UUID skuId, int quantity, UUID reservationId) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("reservation quantity must be positive");
        }
        if (reservations.containsKey(reservationId)) {
            return;
        }
        int available = available(skuId);
        if (available < quantity) {
            throw new InsufficientStockException(skuId);
        }
        availableBySku.put(skuId, available - quantity);
        reservations.put(reservationId, new Reservation(skuId, quantity));
    }

    public void release(UUID reservationId) {
        Reservation reservation = reservations.remove(reservationId);
        if (reservation == null) {
            return;
        }
        availableBySku.merge(reservation.skuId(), reservation.quantity(), Integer::sum);
    }

    public int available(UUID skuId) {
        return availableBySku.getOrDefault(skuId, 0);
    }

    private record Reservation(UUID skuId, int quantity) {
    }
}
