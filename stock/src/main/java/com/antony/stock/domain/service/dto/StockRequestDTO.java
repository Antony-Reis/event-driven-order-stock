package com.antony.stock.domain.service.dto;

import com.antony.stock.infra.persistence.entity.StockEntity;

public record StockRequestDTO(
        String productId,
        Integer quantity
) {
    public StockEntity toEntity() {
        return new StockEntity(this.productId, this.quantity);
    }
}
