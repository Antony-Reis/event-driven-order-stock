package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.interfaces.ProductEventHandler;
import com.antony.orders.exception.ConflictException;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import org.springframework.stereotype.Component;

@Component
public class ProductCreateHandler implements ProductEventHandler {
    private final ProductReplicaRepository productReplicaRepository;

    public ProductCreateHandler(ProductReplicaRepository productReplicaRepository) {
        this.productReplicaRepository = productReplicaRepository;
    }

    @Override
    public void handle(ProductEventDTO event) {
        if (productReplicaRepository.existsById(event.id())){
            throw new ConflictException("Product");
        }
        ProductReplicaEntity product = event.toEntity();
        productReplicaRepository.save(product);
    }
}
