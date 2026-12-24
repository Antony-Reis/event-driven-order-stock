package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.interfaces.StockEventHandler;
import com.antony.orders.exception.DuplicateEventException;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
public class StockUpdateHandler implements StockEventHandler {
    private final StockReplicaRepository stockReplicaRepository;
    private final StockProductCache stockProductCache;

    public StockUpdateHandler(StockReplicaRepository stockReplicaRepository,
                              StockProductCache stockProductCache) {
        this.stockReplicaRepository = stockReplicaRepository;
        this.stockProductCache = stockProductCache;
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
        stockProductCache.evictByStockId(event.id());
    }
}
