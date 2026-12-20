package com.antony.orders.domain.service.dto;

import com.antony.orders.infra.persistence.utils.OrderStatus;

public record OrderUpdateRequestDTO(
        OrderStatus status
) {
}
