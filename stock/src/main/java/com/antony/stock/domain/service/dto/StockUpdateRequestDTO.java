package com.antony.stock.domain.service.dto;

public record StockUpdateRequestDTO(
        Integer quantity,
        Boolean active
) {
}
