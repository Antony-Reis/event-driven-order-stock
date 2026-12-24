package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.query.TextCriteria;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProductReplicaRepository extends MongoRepository<ProductReplicaEntity, String> {
    Page<ProductReplicaEntity> findAllBy(TextCriteria criteria, Pageable pageable);
}
