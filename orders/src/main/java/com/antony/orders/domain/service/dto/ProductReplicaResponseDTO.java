package com.antony.orders.domain.service.dto;

import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductReplicaResponseDTO(
        String id,
        String name,
        String description,
        BigDecimal price,
        Instant createdAt,
        Instant updatedAt,
        Boolean active
) {
    public ProductReplicaResponseDTO(ProductReplicaEntity product) {
        this(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getActive()
        );
    }
}
