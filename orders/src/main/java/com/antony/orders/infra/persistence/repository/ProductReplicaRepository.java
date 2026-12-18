package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProductReplicaRepository extends MongoRepository<ProductReplicaEntity, String> {
}

