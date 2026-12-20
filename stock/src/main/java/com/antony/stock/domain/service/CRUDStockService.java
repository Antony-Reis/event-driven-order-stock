package com.antony.stock.domain.service;

import com.antony.stock.exception.ConflictException;
import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.domain.service.dto.StockRequestDTO;
import com.antony.stock.domain.service.dto.StockResponseDTO;
import com.antony.stock.domain.service.dto.StockUpdateRequestDTO;
import com.antony.stock.domain.service.interfaces.CRUDStockServiceInterface;
import com.antony.stock.infra.persistence.entity.OutboxEntity;
import com.antony.stock.infra.persistence.entity.StockEntity;
import com.antony.stock.infra.persistence.repository.OutboxRepository;
import com.antony.stock.infra.persistence.repository.ProductRepository;
import com.antony.stock.infra.persistence.repository.StockRepository;
import com.antony.stock.infra.persistence.utils.AggregateType;
import com.antony.stock.infra.persistence.utils.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

@Service
public class CRUDStockService implements CRUDStockServiceInterface {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final StockRepository stockRepository;
    private final ProductRepository productRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public CRUDStockService(StockRepository stockRepository,
                            ProductRepository productRepository,
                            OutboxRepository outboxRepository,
                            ObjectMapper objectMapper) {
        this.stockRepository = stockRepository;
        this.productRepository = productRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public StockResponseDTO createStock(StockRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        StockEntity stockEntity = body.toEntity();
        if (!productRepository.existsById(stockEntity.getProductId())) {
            throw new ResourceNotFoundException("Product not found: " + stockEntity.getProductId());
        }
        if (stockRepository.findByProductId(stockEntity.getProductId()).isPresent()) {
            throw new ConflictException("Stock already exists for product: " + stockEntity.getProductId());
        }
        StockEntity saved = stockRepository.save(stockEntity);
        StockResponseDTO response = StockResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.stock_created, response);
        return response;
    }

    @Override
    @Transactional
    public StockResponseDTO updateStock(String id, StockUpdateRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        StockEntity stock = findByIdOrThrow(id);

        Optional.ofNullable(body.quantity()).ifPresent(stock::changeQuantity);
        Optional.ofNullable(body.active()).ifPresent(stock::changeActive);

        StockEntity saved = stockRepository.save(stock);
        StockResponseDTO response = StockResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.stock_updated, response);
        return response;
    }

    @Override
    @Transactional
    public StockResponseDTO deleteStock(String id) {
        StockEntity stock = findByIdOrThrow(id);
        stock.changeActive(false);
        StockEntity saved = stockRepository.save(stock);
        StockResponseDTO response = StockResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.stock_deleted, response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StockResponseDTO> getStocks() {
        return stockRepository.findAll(PageRequest.of(0, DEFAULT_PAGE_SIZE))
                .map(StockResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public StockResponseDTO getStockPerId(String id) {
        return StockResponseDTO.from(findByIdOrThrow(id));
    }

    private StockEntity findByIdOrThrow(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Stock id must not be null or empty");
        }
        return stockRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + id));
    }

    private void saveOutbox(String aggregateId, EventType eventType, StockResponseDTO payload) {
        String json = objectMapper.writeValueAsString(payload);
        OutboxEntity outbox = OutboxEntity.create(AggregateType.stock, aggregateId, eventType, json);
        outboxRepository.save(outbox);
    }
}
