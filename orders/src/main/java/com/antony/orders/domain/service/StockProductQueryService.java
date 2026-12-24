package com.antony.orders.domain.service;

import com.antony.orders.domain.service.dto.ProductReplicaResponseDTO;
import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import com.antony.orders.domain.service.interfaces.StockProductQueryServiceInterface;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.query.TextCriteria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockProductQueryService implements StockProductQueryServiceInterface {
    private final StockReplicaRepository stockReplicaRepository;
    private final ProductReplicaRepository productReplicaRepository;
    private final StockProductCache stockProductCache;

    public StockProductQueryService(StockReplicaRepository stockReplicaRepository,
                                    ProductReplicaRepository productReplicaRepository,
                                    StockProductCache stockProductCache) {
        this.stockReplicaRepository = stockReplicaRepository;
        this.productReplicaRepository = productReplicaRepository;
        this.stockProductCache = stockProductCache;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StockProductResponseDTO> getStocks(Pageable pageable) {

        Page<StockReplicaEntity> stocksPage = stockReplicaRepository.findAll(pageable);

        List<String> productIds = stocksPage.getContent().stream()
                .map(StockReplicaEntity::getProductId)
                .distinct()
                .toList();

        Map<String, ProductReplicaEntity> productsById = productReplicaRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(ProductReplicaEntity::getId, Function.identity()));

        return stocksPage.map(stock ->
                new StockProductResponseDTO(stock, productsById.get(stock.getProductId()))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public StockProductResponseDTO getStockById(String stockId) {
        if (stockId == null || stockId.isBlank()) {
            throw new IllegalArgumentException("Stock id must not be null or empty");
        }

        StockProductResponseDTO cached = stockProductCache.get(stockId);

        if (cached != null) {
            return cached;
        }

        StockReplicaEntity stock = stockReplicaRepository.findById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + stockId));

        ProductReplicaEntity product = productReplicaRepository.findById(stock.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + stock.getProductId()));

        StockProductResponseDTO dto = new StockProductResponseDTO(stock, product);

        stockProductCache.put(dto);

        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StockProductResponseDTO> getStocksByName(String name, Pageable pageable) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Search term must not be null or empty");
        }
        TextCriteria criteria = TextCriteria.forLanguage("portuguese").matching(name);
        Page<ProductReplicaEntity> productsPage = productReplicaRepository.findAllBy(criteria, pageable);

        List<String> productIds = productsPage.getContent().stream()
                .map(ProductReplicaEntity::getId)
                .toList();

        Map<String, StockReplicaEntity> stocksByProductId = stockReplicaRepository.findByProductIdIn(productIds).stream()
                .collect(Collectors.toMap(StockReplicaEntity::getProductId, Function.identity()));

        return productsPage.map(product -> {
            StockReplicaEntity stock = stocksByProductId.get(product.getId());
            return stock == null
                    ? new StockProductResponseDTO(null, null, null, null, null, new ProductReplicaResponseDTO(product))
                    : new StockProductResponseDTO(stock, product);
        });
    }
}
