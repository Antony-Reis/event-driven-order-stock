package com.antony.stock.domain.service.dto;

import com.antony.stock.infra.persistence.entity.ProductEntity;

import java.math.BigDecimal;

public record ProductRequestDTO(
        String name,
        String description,
        BigDecimal price
) {
    public ProductEntity toEntity(){
        return new ProductEntity(this.name, this.description, this.price);
    }
}
