package com.wmapplet.ordering;

import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(UUID merchantId, List<OrderLine> lines, FulfillmentType fulfillmentType) {
    public CreateOrderCommand {
        lines = List.copyOf(lines);
    }
}
