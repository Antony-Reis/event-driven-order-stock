package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.interfaces.StockEventHandler;
import com.antony.orders.exception.ConflictException;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import org.springframework.stereotype.Component;

@Component
public class StockCreateHandler implements StockEventHandler {
    private final StockReplicaRepository stockReplicaRepository;

    public StockCreateHandler(StockReplicaRepository stockReplicaRepository) {
        this.stockReplicaRepository = stockReplicaRepository;
    }

    @Override
    public void handle(StockEventDTO event) {
        if (stockReplicaRepository.existsById(event.id())) {
            throw new ConflictException("Stock");
        }
        StockReplicaEntity stock = event.toEntity();
        stockReplicaRepository.save(stock);
    }
}
