package com.antony.stock.domain.service.dto;

import com.antony.stock.infra.persistence.entity.StockEntity;

import java.time.Instant;

public record StockResponseDTO(
        String id,
        String productId,
        Integer quantity,
        Instant createdAt,
        Instant updatedAt,
        Boolean active
) {
    public static StockResponseDTO from(StockEntity stock) {
        return new StockResponseDTO(
                stock.getId(),
                stock.getProductId(),
                stock.getQuantity(),
                stock.getCreatedAt(),
                stock.getUpdatedAt(),
                stock.getActive()
        );
    }
}
