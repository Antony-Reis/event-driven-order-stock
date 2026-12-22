package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.interfaces.StockEventHandler;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import org.springframework.stereotype.Component;

@Component
public class StockDeleteHandler implements StockEventHandler {
    private final StockReplicaRepository stockReplicaRepository;

    public StockDeleteHandler(StockReplicaRepository stockReplicaRepository) {
        this.stockReplicaRepository = stockReplicaRepository;
    }

    @Override
    public void handle(StockEventDTO event) {
        StockReplicaEntity stock = stockReplicaRepository.findById(event.id())
                .orElseThrow(() -> new ResourceNotFoundException("Stock"));

        stock.changeActive(false);
        stockReplicaRepository.save(stock);
    }
}
