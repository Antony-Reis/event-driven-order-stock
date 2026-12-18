package com.antony.stock.infra.persistence.repository;

import com.antony.stock.infra.persistence.entity.StockEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface StockRepository extends MongoRepository<StockEntity, String> {

    Optional<StockEntity> findByProductId(String productId);
}
