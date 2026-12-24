package com.antony.stock.domain.service;

import com.antony.stock.domain.service.dto.StockRequestDTO;
import com.antony.stock.domain.service.dto.StockResponseDTO;
import com.antony.stock.domain.service.dto.StockUpdateRequestDTO;
import com.antony.stock.exception.ConflictException;
import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.infra.persistence.entity.OutboxEntity;
import com.antony.stock.infra.persistence.entity.StockEntity;
import com.antony.stock.infra.persistence.repository.OutboxRepository;
import com.antony.stock.infra.persistence.repository.ProductRepository;
import com.antony.stock.infra.persistence.repository.StockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CRUDStockServiceTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private CRUDStockService service;

    @Test
    @DisplayName("createStock: deve criar estoque para produto existente e gravar outbox")
    void createStock_success() {
        when(productRepository.existsById("prod-1")).thenReturn(true);
        when(stockRepository.findByProductId("prod-1")).thenReturn(Optional.empty());
        when(stockRepository.save(any(StockEntity.class))).thenAnswer(inv -> {
            StockEntity entity = inv.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", "stk-1");
            return entity;
        });
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"stk-1\"}");

        StockResponseDTO response = service.createStock(new StockRequestDTO("prod-1", 50));

        assertEquals("stk-1", response.id());
        assertEquals("prod-1", response.productId());
        assertEquals(50, response.quantity());
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("createStock: deve lançar IllegalArgumentException quando body é nulo")
    void createStock_nullBody_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.createStock(null));
        verifyNoInteractions(stockRepository, outboxRepository);
    }

    @Test
    @DisplayName("createStock: deve lançar ResourceNotFoundException quando produto não existe")
    void createStock_productNotFound_throwsNotFound() {
        when(productRepository.existsById("prod-404")).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> service.createStock(new StockRequestDTO("prod-404", 10)));
        verify(stockRepository, never()).save(any());
    }

    @Test
    @DisplayName("createStock: deve lançar ConflictException quando já existe estoque para o produto")
    void createStock_alreadyExists_throwsConflict() {
        when(productRepository.existsById("prod-1")).thenReturn(true);
        when(stockRepository.findByProductId("prod-1")).thenReturn(Optional.of(existingStock("stk-1", "prod-1", 10)));

        assertThrows(ConflictException.class,
                () -> service.createStock(new StockRequestDTO("prod-1", 20)));
        verify(stockRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateStock: deve atualizar quantidade e active e gravar outbox")
    void updateStock_success() {
        StockEntity stock = existingStock("stk-1", "prod-1", 10);
        when(stockRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"stk-1\"}");

        StockResponseDTO response = service.updateStock("stk-1", new StockUpdateRequestDTO(80, true));

        assertEquals(80, response.quantity());
        assertTrue(response.active());
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("updateStock: deve lançar erro para body nulo ou estoque inexistente")
    void updateStock_errors() {
        assertThrows(IllegalArgumentException.class, () -> service.updateStock("stk-1", null));

        when(stockRepository.findById("stk-404")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateStock("stk-404", new StockUpdateRequestDTO(10, true)));
    }

    @Test
    @DisplayName("deleteStock: deve desativar estoque (soft delete) e gravar outbox")
    void deleteStock_success() {
        StockEntity stock = existingStock("stk-1", "prod-1", 10);
        when(stockRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(stockRepository.save(stock)).thenReturn(stock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"stk-1\"}");

        StockResponseDTO response = service.deleteStock("stk-1");

        assertFalse(response.active());
        verify(outboxRepository).save(any(OutboxEntity.class));
    }

    @Test
    @DisplayName("getStocks e getStockPerId: sucesso e erros de busca")
    void getStocksAndById_successAndErrors() {
        StockEntity stock = existingStock("stk-1", "prod-1", 10);
        when(stockRepository.findAll(PageRequest.of(0, 20))).thenReturn(new PageImpl<>(List.of(stock)));
        when(stockRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(stockRepository.findById("stk-404")).thenReturn(Optional.empty());

        Page<StockResponseDTO> page = service.getStocks();
        assertEquals(1, page.getTotalElements());

        StockResponseDTO found = service.getStockPerId("stk-1");
        assertEquals("stk-1", found.id());

        assertThrows(IllegalArgumentException.class, () -> service.getStockPerId(" "));
        assertThrows(ResourceNotFoundException.class, () -> service.getStockPerId("stk-404"));
    }

    private StockEntity existingStock(String id, String productId, int quantity) {
        StockEntity stock = new StockEntity(productId, quantity);
        ReflectionTestUtils.setField(stock, "id", id);
        return stock;
    }
}
