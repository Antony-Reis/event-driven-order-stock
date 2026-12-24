package com.antony.stock.infra.persistence.repository;

import com.antony.stock.infra.persistence.entity.ProcessedEventEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProcessedEventRepository extends MongoRepository<ProcessedEventEntity, String> {
}
