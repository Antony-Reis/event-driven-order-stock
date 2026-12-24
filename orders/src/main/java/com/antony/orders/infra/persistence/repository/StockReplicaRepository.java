package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface StockReplicaRepository extends MongoRepository<StockReplicaEntity, String> {
    List<StockReplicaEntity> findByProductIdIn(List<String> productIds);
}
