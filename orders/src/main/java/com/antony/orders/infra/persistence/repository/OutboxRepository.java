package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.OutboxEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OutboxRepository extends MongoRepository<OutboxEntity, String> {
}

