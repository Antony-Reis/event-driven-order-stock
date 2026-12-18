package com.antony.orders.infra.persistence.repository;

import com.antony.orders.infra.persistence.entity.OrderEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface OrderRepository extends MongoRepository<OrderEntity, String> {
}

