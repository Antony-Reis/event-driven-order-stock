package com.antony.stock.domain.service.dto;

import com.antony.stock.infra.persistence.entity.ProductEntity;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponseDTO(
        String id,
        String name,
        String description,
        BigDecimal price,
        Instant createdAt,
        Instant updatedAt,
        Boolean active
) {
    public static ProductResponseDTO from(ProductEntity product) {
        return new ProductResponseDTO(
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
