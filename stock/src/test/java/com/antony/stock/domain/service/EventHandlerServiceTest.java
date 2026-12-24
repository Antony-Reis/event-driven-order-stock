package com.antony.stock.domain.service;

import com.antony.stock.domain.service.dto.OrderEventDTO;
import com.antony.stock.exception.InsufficientStockException;
import com.antony.stock.exception.ResourceNotFoundException;
import com.antony.stock.infra.persistence.entity.ProcessedEventEntity;
import com.antony.stock.infra.persistence.entity.StockEntity;
import com.antony.stock.infra.persistence.repository.ProcessedEventRepository;
import com.antony.stock.infra.persistence.repository.StockRepository;
import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventHandlerServiceTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private ProcessedEventRepository processedEventRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private EventHandlerService service;

    @Test
    @DisplayName("handler: deve decrementar estoque atomicamente e registrar evento em processed_events")
    void handler_success() {
        OrderEventDTO event = new OrderEventDTO("ord-1", "stk-1", "user-1", 3, Instant.now(), "confirmed");
        UpdateResult updateResult = mock(UpdateResult.class);
        when(updateResult.getModifiedCount()).thenReturn(1L);

        when(processedEventRepository.existsById("ord-1")).thenReturn(false);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(StockEntity.class)))
                .thenReturn(updateResult);

        service.handler(event);

        verify(mongoTemplate).updateFirst(any(Query.class), any(Update.class), eq(StockEntity.class));
        verify(processedEventRepository).insert(any(ProcessedEventEntity.class));
    }

    @Test
    @DisplayName("handler: deve ignorar evento já processado (idempotência)")
    void handler_alreadyProcessed_ignores() {
        OrderEventDTO event = new OrderEventDTO("ord-1", "stk-1", "user-1", 3, Instant.now(), "confirmed");
        when(processedEventRepository.existsById("ord-1")).thenReturn(true);

        service.handler(event);

        verifyNoInteractions(mongoTemplate, stockRepository);
        verify(processedEventRepository, never()).insert(any(ProcessedEventEntity.class));
    }

    @Test
    @DisplayName("handler: deve lançar IllegalArgumentException quando evento ou id é nulo/vazio")
    void handler_invalidEvent_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.handler(null));

        OrderEventDTO blankId = new OrderEventDTO(" ", "stk-1", "user-1", 1, Instant.now(), "confirmed");
        assertThrows(IllegalArgumentException.class, () -> service.handler(blankId));
    }

    @Test
    @DisplayName("handler: deve lançar ResourceNotFoundException quando estoque não existe")
    void handler_stockNotFound_throwsNotFound() {
        OrderEventDTO event = new OrderEventDTO("ord-1", "stk-404", "user-1", 3, Instant.now(), "confirmed");
        UpdateResult updateResult = mock(UpdateResult.class);
        when(updateResult.getModifiedCount()).thenReturn(0L);

        when(processedEventRepository.existsById("ord-1")).thenReturn(false);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(StockEntity.class)))
                .thenReturn(updateResult);
        when(stockRepository.findById("stk-404")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.handler(event));
        verify(processedEventRepository, never()).insert(any(ProcessedEventEntity.class));
    }

    @Test
    @DisplayName("handler: deve lançar InsufficientStockException quando estoque é menor que o solicitado")
    void handler_insufficientStock_throwsInsufficientStock() {
        OrderEventDTO event = new OrderEventDTO("ord-1", "stk-1", "user-1", 10, Instant.now(), "confirmed");
        UpdateResult updateResult = mock(UpdateResult.class);
        when(updateResult.getModifiedCount()).thenReturn(0L);

        when(processedEventRepository.existsById("ord-1")).thenReturn(false);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(StockEntity.class)))
                .thenReturn(updateResult);
        when(stockRepository.findById("stk-1")).thenReturn(Optional.of(new StockEntity("prod-1", 4)));

        assertThrows(InsufficientStockException.class, () -> service.handler(event));
        verify(processedEventRepository, never()).insert(any(ProcessedEventEntity.class));
    }

    @Test
    @DisplayName("handler: deve relançar DuplicateKeyException em corrida concorrente do mesmo evento")
    void handler_concurrentDuplicate_rethrowsForRollback() {
        OrderEventDTO event = new OrderEventDTO("ord-1", "stk-1", "user-1", 2, Instant.now(), "confirmed");
        UpdateResult updateResult = mock(UpdateResult.class);
        when(updateResult.getModifiedCount()).thenReturn(1L);

        when(processedEventRepository.existsById("ord-1")).thenReturn(false);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(StockEntity.class)))
                .thenReturn(updateResult);
        when(processedEventRepository.insert(any(ProcessedEventEntity.class)))
                .thenThrow(new DuplicateKeyException("duplicate"));

        assertThrows(DuplicateKeyException.class, () -> service.handler(event));
    }
}
