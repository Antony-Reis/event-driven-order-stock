package com.antony.orders.domain.factory.dto;

import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductEventDTO(
        String id,
        String name,
        String description,
        BigDecimal price,
        Instant createdAt,
        Instant updatedAt,
        Boolean active
) {
    public ProductReplicaEntity toEntity() {
        return new ProductReplicaEntity(
                this.id,
                this.name,
                this.description,
                this.price,
                this.createdAt,
                this.updatedAt,
                this.active
        );
    }
}
