package com.antony.stock.domain.service;

import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.domain.service.dto.ProductRequestDTO;
import com.antony.stock.domain.service.dto.ProductResponseDTO;
import com.antony.stock.domain.service.dto.ProductUpdateRequestDTO;
import com.antony.stock.domain.service.interfaces.CRUDProductServiceInterface;
import com.antony.stock.infra.persistence.entity.OutboxEntity;
import com.antony.stock.infra.persistence.entity.ProductEntity;
import com.antony.stock.infra.persistence.repository.OutboxRepository;
import com.antony.stock.infra.persistence.repository.ProductRepository;
import com.antony.stock.infra.persistence.utils.AggregateType;
import com.antony.stock.infra.persistence.utils.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

@Service
public class CRUDProductService implements CRUDProductServiceInterface {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ProductRepository productRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public CRUDProductService(ProductRepository productRepository,
                              OutboxRepository outboxRepository,
                              ObjectMapper objectMapper) {
        this.productRepository = productRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        ProductEntity saved = productRepository.save(body.toEntity());
        ProductResponseDTO response = ProductResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.product_created, response);
        return response;
    }

    @Override
    @Transactional
    public ProductResponseDTO updateProduct(String id, ProductUpdateRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        ProductEntity product = findByIdOrThrow(id);

        Optional.ofNullable(body.description()).ifPresent(product::changeDescription);
        Optional.ofNullable(body.price()).ifPresent(product::changePrice);
        Optional.ofNullable(body.active()).ifPresent(product::changeActive);

        ProductEntity saved = productRepository.save(product);
        ProductResponseDTO response = ProductResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.product_updated, response);
        return response;
    }

    @Override
    @Transactional
    public ProductResponseDTO deleteProduct(String id) {
        ProductEntity product = findByIdOrThrow(id);
        product.changeActive(false);
        ProductEntity saved = productRepository.save(product);
        ProductResponseDTO response = ProductResponseDTO.from(saved);
        saveOutbox(saved.getId(), EventType.product_deleted, response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> getProducts() {
        return productRepository.findAll(PageRequest.of(0, DEFAULT_PAGE_SIZE))
                .map(ProductResponseDTO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponseDTO getProductPerId(String id) {
        return ProductResponseDTO.from(findByIdOrThrow(id));
    }

    private ProductEntity findByIdOrThrow(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Product id must not be null or empty");
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private void saveOutbox(String aggregateId, EventType eventType, ProductResponseDTO payload) {
        String json = objectMapper.writeValueAsString(payload);
        OutboxEntity outbox = OutboxEntity.create(AggregateType.product, aggregateId, eventType, json);
        outboxRepository.save(outbox);
    }
}
