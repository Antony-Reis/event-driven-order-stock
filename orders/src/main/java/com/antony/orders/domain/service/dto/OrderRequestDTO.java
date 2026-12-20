package com.antony.orders.domain.service.dto;

import com.antony.orders.infra.persistence.entity.OrderEntity;

public record OrderRequestDTO(
        String stockId,
        String userId,
        Integer quantity
) {
    public OrderEntity toEntity() {
        return new OrderEntity(this.stockId, this.userId, this.quantity);
    }
}
