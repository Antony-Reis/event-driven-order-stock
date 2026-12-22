package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.interfaces.StockEventHandler;
import com.antony.orders.exception.DuplicateEventException;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;

import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StockUpdateHandler implements StockEventHandler {
    private final StockReplicaRepository stockReplicaRepository;

    public StockUpdateHandler(StockReplicaRepository stockReplicaRepository) {
        this.stockReplicaRepository = stockReplicaRepository;
    }

    @Override
    public void handle(StockEventDTO event) {
        StockReplicaEntity stock = stockReplicaRepository.findById(event.id())
                .orElseThrow(() -> new ResourceNotFoundException("Stock"));
        if (event.updatedAt() != null && Objects.equals(stock.getUpdatedAt(), event.updatedAt())) {
            throw new DuplicateEventException("Stock already updated at: " + event.updatedAt());
        }
        Optional.ofNullable(event.quantity()).ifPresent(stock::changeQuantity);
        Optional.ofNullable(event.active()).ifPresent(stock::changeActive);
        stock.touch(event.updatedAt());

        stockReplicaRepository.save(stock);
    }
}
