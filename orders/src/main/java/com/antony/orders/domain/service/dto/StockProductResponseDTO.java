package com.antony.orders.domain.service.dto;

import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;

import java.time.Instant;

public record StockProductResponseDTO(
        String id,
        Integer quantity,
        Instant createdAt,
        Instant updatedAt,
        Boolean active,
        ProductReplicaResponseDTO product
) {
    public StockProductResponseDTO(StockReplicaEntity stock, ProductReplicaEntity product) {
        this(
                stock.getId(),
                stock.getQuantity(),
                stock.getCreatedAt(),
                stock.getUpdatedAt(),
                stock.getActive(),
                product == null ? null : new ProductReplicaResponseDTO(product)
        );
    }
}
