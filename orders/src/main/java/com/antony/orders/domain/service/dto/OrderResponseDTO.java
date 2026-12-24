package com.antony.orders.domain.service.dto;

import com.antony.orders.infra.persistence.entity.OrderEntity;
import com.antony.orders.infra.persistence.utils.OrderStatus;

import java.time.Instant;

public record OrderResponseDTO(
        String id,
        String stockId,
        String userId,
        Integer quantity,
        Instant createdAt,
        OrderStatus status
) {
    public OrderResponseDTO(OrderEntity order) {
        this(
                order.getId(),
                order.getStockId(),
                order.getUserId(),
                order.getQuantity(),
                order.getCreatedAt(),
                order.getStatus()
        );
    }
}
