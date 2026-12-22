package com.antony.orders.domain.factory.dto;

import com.antony.orders.infra.persistence.entity.StockReplicaEntity;

import java.time.Instant;

public record StockEventDTO(
        String id,
        String productId,
        Integer quantity,
        Instant createdAt,
        Instant updatedAt,
        Boolean active
) {
    public StockReplicaEntity toEntity() {
        return new StockReplicaEntity(
                this.id,
                this.productId,
                this.quantity,
                this.createdAt,
                this.updatedAt,
                this.active
        );
    }
}
