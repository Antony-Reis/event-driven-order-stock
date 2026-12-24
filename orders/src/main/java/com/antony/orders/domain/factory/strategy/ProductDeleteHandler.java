package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.interfaces.ProductEventHandler;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import org.springframework.stereotype.Component;

@Component
public class ProductDeleteHandler implements ProductEventHandler {
    private final ProductReplicaRepository productReplicaRepository;
    private final StockProductCache stockProductCache;

    public ProductDeleteHandler(ProductReplicaRepository productReplicaRepository,
                                StockProductCache stockProductCache) {
        this.productReplicaRepository = productReplicaRepository;
        this.stockProductCache = stockProductCache;
    }

    @Override
    public void handle(ProductEventDTO event) {
        ProductReplicaEntity product = productReplicaRepository.findById(event.id())
                .orElseThrow(() -> new ResourceNotFoundException("Product"));

        product.changeActive(false);
        productReplicaRepository.save(product);
        stockProductCache.evictByProductId(event.id());
    }
}
