package com.antony.orders.domain.factory.interfaces;

import com.antony.orders.domain.factory.dto.StockEventDTO;

public interface StockEventHandler {
    void handle(StockEventDTO event);
}
