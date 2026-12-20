package com.antony.stock.domain.service.dto;

import java.math.BigDecimal;

public record ProductUpdateRequestDTO(
        String name,
        String description,
        BigDecimal price,
        Boolean active
) {
}
