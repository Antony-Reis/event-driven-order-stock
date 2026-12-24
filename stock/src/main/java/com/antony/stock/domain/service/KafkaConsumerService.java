package com.antony.stock.domain.service;

import com.antony.stock.domain.service.dto.OrderEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class KafkaConsumerService {
    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final EventHandlerService eventHandlerService;
    private final ObjectMapper objectMapper;

    public KafkaConsumerService(EventHandlerService eventHandlerService, ObjectMapper objectMapper) {
        this.eventHandlerService = eventHandlerService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "order")
    public void consumeOrder(@Payload String payload) {
        OrderEventDTO eventDTO = objectMapper.readValue(payload, OrderEventDTO.class);
        eventHandlerService.handler(eventDTO);
        log.info("Processed order event for order {}", eventDTO.id());
    }
}
