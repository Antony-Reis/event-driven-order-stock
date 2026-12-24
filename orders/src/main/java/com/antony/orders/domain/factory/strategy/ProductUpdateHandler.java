package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.interfaces.ProductEventHandler;
import com.antony.orders.exception.DuplicateEventException;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
public class ProductUpdateHandler implements ProductEventHandler {
    private final ProductReplicaRepository productReplicaRepository;
    private final StockProductCache stockProductCache;

    public ProductUpdateHandler(ProductReplicaRepository productReplicaRepository,
                                StockProductCache stockProductCache) {
        this.productReplicaRepository = productReplicaRepository;
        this.stockProductCache = stockProductCache;
    }

    @Override
    public void handle(ProductEventDTO event) {
        ProductReplicaEntity product = productReplicaRepository.findById(event.id())
                .orElseThrow(() -> new ResourceNotFoundException("Product"));
        if (event.updatedAt() != null && Objects.equals(product.getUpdatedAt(), event.updatedAt())) {
            throw new DuplicateEventException("Product already updated at: " + event.updatedAt());
        }
        Optional.ofNullable(event.description()).ifPresent(product::changeDescription);
        Optional.ofNullable(event.price()).ifPresent(product::changePrice);
        Optional.ofNullable(event.active()).ifPresent(product::changeActive);
        product.touch(event.updatedAt());

        productReplicaRepository.save(product);
        stockProductCache.evictByProductId(event.id());
    }
}
