package com.antony.stock.domain.service.dto;

import java.time.Instant;

public record OrderEventDTO(
        String id,
        String stockId,
        String userId,
        Integer quantity,
        Instant createdAt,
        String status
) {
}
