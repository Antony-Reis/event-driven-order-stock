package com.antony.orders.domain.factory.interfaces;

import com.antony.orders.domain.factory.dto.ProductEventDTO;

public interface ProductEventHandler {
    void handle(ProductEventDTO event);
}
