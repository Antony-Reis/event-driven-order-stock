package com.antony.orders.domain.service;

import com.antony.orders.domain.factory.EventHandlerFactory;
import com.antony.orders.domain.factory.dto.ProductEventDTO;
import com.antony.orders.domain.factory.dto.StockEventDTO;
import com.antony.orders.domain.factory.utils.ProductEventType;
import com.antony.orders.domain.factory.utils.StockEventType;
import com.antony.orders.exception.ConflictException;
import com.antony.orders.exception.DuplicateEventException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Service
public class KafkaConsumerService {
    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final EventHandlerFactory eventHandlerFactory;
    private final ObjectMapper objectMapper;

    public KafkaConsumerService(EventHandlerFactory eventHandlerFactory, ObjectMapper objectMapper) {
        this.eventHandlerFactory = eventHandlerFactory;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "product")
    public void consumeProduct(ConsumerRecord<String, String> record) {
        ProductEventType eventType = ProductEventType.valueOf(readHeader(record, "eventType"));
        ProductEventDTO event = objectMapper.readValue(record.value(), ProductEventDTO.class);
        try {
            eventHandlerFactory.productHandler(eventType, event);
            log.info("Processed product event {} for key {}", eventType, record.key());
        } catch (ConflictException | DuplicateEventException ex) {
            log.warn("Ignoring duplicate product event {} for key {}: {}", eventType, record.key(), ex.getMessage());
        }
    }

    @KafkaListener(topics = "stock")
    public void consumeStock(ConsumerRecord<String, String> record) {
        StockEventType eventType = StockEventType.valueOf(readHeader(record, "eventType"));
        StockEventDTO event = objectMapper.readValue(record.value(), StockEventDTO.class);
        try {
            eventHandlerFactory.stockHandler(eventType, event);
            log.info("Processed stock event {} for key {}", eventType, record.key());
        } catch (ConflictException | DuplicateEventException ex) {
            log.warn("Ignoring duplicate stock event {} for key {}: {}", eventType, record.key(), ex.getMessage());
        }
    }

    private String readHeader(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null || header.value() == null) {
            throw new IllegalArgumentException("Missing Kafka header: " + name);
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
