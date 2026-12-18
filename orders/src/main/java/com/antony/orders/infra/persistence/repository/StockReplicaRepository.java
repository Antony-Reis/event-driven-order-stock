package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StockReplicaRepository extends MongoRepository<StockReplicaEntity, String> {
}

