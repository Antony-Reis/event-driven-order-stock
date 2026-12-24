package com.antony.stock.domain.service;

import com.antony.stock.domain.service.dto.OrderEventDTO;
import com.antony.stock.exception.InsufficientStockException;
import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.infra.persistence.entity.ProcessedEventEntity;
import com.antony.stock.infra.persistence.entity.StockEntity;
import com.antony.stock.infra.persistence.repository.ProcessedEventRepository;
import com.antony.stock.infra.persistence.repository.StockRepository;
import com.mongodb.client.result.UpdateResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class EventHandlerService {
    private static final Logger log = LoggerFactory.getLogger(EventHandlerService.class);

    private final StockRepository stockRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final MongoTemplate mongoTemplate;

    public EventHandlerService(StockRepository stockRepository,
                               ProcessedEventRepository processedEventRepository,
                               MongoTemplate mongoTemplate) {
        this.stockRepository = stockRepository;
        this.processedEventRepository = processedEventRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Transactional
    public void handler(OrderEventDTO eventDTO) {
        if (eventDTO == null || eventDTO.id() == null || eventDTO.id().isBlank()) {
            throw new IllegalArgumentException("Event id must not be null or empty");
        }
        if (processedEventRepository.existsById(eventDTO.id())) {
            log.info("Ignoring already processed order event: {}", eventDTO.id());
            return;
        }

        Query query = Query.query(
                Criteria.where("_id").is(eventDTO.stockId())
                        .and("quantity").gte(eventDTO.quantity())
        );
        Update update = new Update()
                .inc("quantity", -eventDTO.quantity())
                .set("updatedAt", Instant.now());

        UpdateResult result = mongoTemplate.updateFirst(query, update, StockEntity.class);
        if (result.getModifiedCount() == 0) {
            StockEntity stock = stockRepository.findById(eventDTO.stockId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + eventDTO.stockId()));
            throw new InsufficientStockException(
                    "Insufficient stock for id: " + eventDTO.stockId()
                            + ". Available: " + stock.getQuantity()
                            + ", requested: " + eventDTO.quantity()
            );
        }

        try {
            processedEventRepository.insert(new ProcessedEventEntity(eventDTO.id()));
        } catch (DuplicateKeyException ex) {
            log.info("Concurrent duplicate order event detected: {}", eventDTO.id());
            throw ex;
        }
    }
}
