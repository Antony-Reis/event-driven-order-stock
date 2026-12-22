package com.antony.orders.domain.factory.strategy;

import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.interfaces.ProductEventHandler;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;

import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ProductDeleteHandler implements ProductEventHandler {
    private final ProductReplicaRepository productReplicaRepository;

    public ProductDeleteHandler(ProductReplicaRepository productReplicaRepository) {
        this.productReplicaRepository = productReplicaRepository;
    }

    @Override
    public void handle(ProductEventDTO event) {
        ProductReplicaEntity product = productReplicaRepository.findById(event.id())
                .orElseThrow(() -> new ResourceNotFoundException("Product"));

        product.changeActive(false);
        productReplicaRepository.save(product);
    }
}
