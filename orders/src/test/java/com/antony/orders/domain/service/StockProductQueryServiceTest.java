package com.antony.orders.domain.service;

import com.antony.orders.domain.service.dto.ProductReplicaResponseDTO;
import com.antony.orders.domain.service.dto.StockProductResponseDTO;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.query.TextCriteria;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockProductQueryServiceTest {

    @Mock
    private StockReplicaRepository stockReplicaRepository;

    @Mock
    private ProductReplicaRepository productReplicaRepository;

    @Mock
    private StockProductCache stockProductCache;

    @InjectMocks
    private StockProductQueryService service;

    @Test
    @DisplayName("getStocks: deve retornar página de estoques associados aos produtos")
    void getStocks_success() {
        Pageable pageable = PageRequest.of(0, 20);
        StockReplicaEntity stock = new StockReplicaEntity("stk-1", "prod-1", 50, Instant.now(), null, true);
        ProductReplicaEntity product = new ProductReplicaEntity(
                "prod-1", "Teclado", "RGB", new BigDecimal("299.90"), Instant.now(), null, true);

        when(stockReplicaRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(stock)));
        when(productReplicaRepository.findAllById(List.of("prod-1"))).thenReturn(List.of(product));

        Page<StockProductResponseDTO> result = service.getStocks(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("stk-1", result.getContent().get(0).id());
        assertEquals("Teclado", result.getContent().get(0).product().name());
    }

    @Test
    @DisplayName("getStockById: deve retornar do cache Redis em cache hit sem consultar MongoDB")
    void getStockById_cacheHit() {
        StockProductResponseDTO cached = new StockProductResponseDTO(
                "stk-1", 50, Instant.now(), null, true,
                new ProductReplicaResponseDTO("prod-1", "Teclado", "RGB", new BigDecimal("299.90"), Instant.now(), null, true)
        );
        when(stockProductCache.get("stk-1")).thenReturn(cached);

        StockProductResponseDTO result = service.getStockById("stk-1");

        assertEquals(cached, result);
        verifyNoInteractions(stockReplicaRepository, productReplicaRepository);
    }

    @Test
    @DisplayName("getStockById: deve buscar no MongoDB em cache miss e salvar no cache Redis")
    void getStockById_cacheMiss_success() {
        StockReplicaEntity stock = new StockReplicaEntity("stk-1", "prod-1", 50, Instant.now(), null, true);
        ProductReplicaEntity product = new ProductReplicaEntity(
                "prod-1", "Teclado", "RGB", new BigDecimal("299.90"), Instant.now(), null, true);

        when(stockProductCache.get("stk-1")).thenReturn(null);
        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-1")).thenReturn(Optional.of(product));

        StockProductResponseDTO result = service.getStockById("stk-1");

        assertEquals("stk-1", result.id());
        assertEquals("prod-1", result.product().id());
        verify(stockProductCache).put(result);
    }

    @Test
    @DisplayName("getStockById: deve lançar erro quando id é vazio, estoque não existe ou produto não existe")
    void getStockById_errors() {
        assertThrows(IllegalArgumentException.class, () -> service.getStockById(" "));

        when(stockProductCache.get("stk-404")).thenReturn(null);
        when(stockReplicaRepository.findById("stk-404")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getStockById("stk-404"));

        StockReplicaEntity stock = new StockReplicaEntity("stk-2", "prod-404", 10, Instant.now(), null, true);
        when(stockProductCache.get("stk-2")).thenReturn(null);
        when(stockReplicaRepository.findById("stk-2")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-404")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getStockById("stk-2"));
    }

    @Test
    @DisplayName("getStocksByName: deve buscar produtos via TextCriteria e associar estoques")
    void getStocksByName_success() {
        Pageable pageable = PageRequest.of(0, 20);
        ProductReplicaEntity product = new ProductReplicaEntity(
                "prod-1", "Teclado Mecânico", "RGB", new BigDecimal("299.90"), Instant.now(), null, true);
        StockReplicaEntity stock = new StockReplicaEntity("stk-1", "prod-1", 20, Instant.now(), null, true);

        when(productReplicaRepository.findAllBy(any(TextCriteria.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(product)));
        when(stockReplicaRepository.findByProductIdIn(List.of("prod-1"))).thenReturn(List.of(stock));

        Page<StockProductResponseDTO> result = service.getStocksByName("Teclado", pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("stk-1", result.getContent().get(0).id());
        assertEquals("Teclado Mecânico", result.getContent().get(0).product().name());
    }

    @Test
    @DisplayName("getStocksByName: deve lançar IllegalArgumentException quando termo é nulo ou vazio")
    void getStocksByName_blankTerm_throwsIllegalArgument() {
        Pageable pageable = PageRequest.of(0, 20);

        assertThrows(IllegalArgumentException.class, () -> service.getStocksByName("  ", pageable));
        assertThrows(IllegalArgumentException.class, () -> service.getStocksByName(null, pageable));
        verifyNoInteractions(productReplicaRepository, stockReplicaRepository);
    }
}
