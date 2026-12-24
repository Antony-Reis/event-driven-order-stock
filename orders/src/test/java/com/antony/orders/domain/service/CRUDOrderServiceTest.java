package com.antony.orders.domain.service;

import com.antony.orders.domain.service.dto.OrderRequestDTO;
import com.antony.orders.domain.service.dto.OrderResponseDTO;
import com.antony.orders.exception.ConflictException;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.OrderEntity;
import com.antony.orders.infra.persistence.entity.OutboxEntity;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.OrderRepository;
import com.antony.orders.infra.persistence.repository.OutboxRepository;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import com.antony.orders.infra.persistence.utils.OrderStatus;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CRUDOrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StockReplicaRepository stockReplicaRepository;

    @Mock
    private ProductReplicaRepository productReplicaRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private StockProductCache stockProductCache;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private CRUDOrderService service;

    @Test
    @DisplayName("createOrder: deve criar pedido quando estoque e produto estão ativos e há quantidade suficiente")
    void createOrder_success() {
        StockReplicaEntity stock = activeStock("stk-1", "prod-1", 10);
        ProductReplicaEntity product = activeProduct("prod-1");

        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-1")).thenReturn(Optional.of(product));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(inv -> {
            OrderEntity entity = inv.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", "ord-1");
            return entity;
        });

        OrderResponseDTO response = service.createOrder(new OrderRequestDTO("stk-1", "user-1", 3));

        assertEquals("ord-1", response.id());
        assertEquals("stk-1", response.stockId());
        assertEquals(3, response.quantity());
        assertEquals(OrderStatus.pending, response.status());
        verify(orderRepository).save(any(OrderEntity.class));
    }

    @Test
    @DisplayName("createOrder: deve lançar IllegalArgumentException quando body é nulo")
    void createOrder_nullBody_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.createOrder(null));
        verifyNoInteractions(orderRepository);
    }

    @Test
    @DisplayName("createOrder: deve lançar ResourceNotFoundException quando estoque não existe")
    void createOrder_stockNotFound_throwsNotFound() {
        when(stockReplicaRepository.findById("stk-404")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.createOrder(new OrderRequestDTO("stk-404", "user-1", 1)));
    }

    @Test
    @DisplayName("createOrder: deve lançar ConflictException quando estoque está inativo")
    void createOrder_inactiveStock_throwsConflict() {
        StockReplicaEntity stock = new StockReplicaEntity("stk-1", "prod-1", 10, Instant.now(), null, false);
        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));

        assertThrows(ConflictException.class,
                () -> service.createOrder(new OrderRequestDTO("stk-1", "user-1", 1)));
    }

    @Test
    @DisplayName("createOrder: deve lançar ConflictException quando produto está inativo")
    void createOrder_inactiveProduct_throwsConflict() {
        StockReplicaEntity stock = activeStock("stk-1", "prod-1", 10);
        ProductReplicaEntity product = new ProductReplicaEntity(
                "prod-1", "Teclado", "Switch blue", new BigDecimal("299.90"), Instant.now(), null, false);

        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-1")).thenReturn(Optional.of(product));

        assertThrows(ConflictException.class,
                () -> service.createOrder(new OrderRequestDTO("stk-1", "user-1", 1)));
    }

    @Test
    @DisplayName("createOrder: deve lançar ConflictException quando quantidade solicitada excede o estoque")
    void createOrder_insufficientStock_throwsConflict() {
        StockReplicaEntity stock = activeStock("stk-1", "prod-1", 2);
        ProductReplicaEntity product = activeProduct("prod-1");

        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-1")).thenReturn(Optional.of(product));

        assertThrows(ConflictException.class,
                () -> service.createOrder(new OrderRequestDTO("stk-1", "user-1", 5)));
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("confirmOrder: deve confirmar pedido pending, descontar réplica, salvar outbox e invalidar cache")
    void confirmOrder_success() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 3);
        StockReplicaEntity stock = activeStock("stk-1", "prod-1", 10);
        ProductReplicaEntity product = activeProduct("prod-1");

        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));
        when(stockReplicaRepository.findById("stk-1")).thenReturn(Optional.of(stock));
        when(productReplicaRepository.findById("prod-1")).thenReturn(Optional.of(product));
        when(orderRepository.save(order)).thenReturn(order);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"id\":\"ord-1\"}");

        OrderResponseDTO response = service.confirmOrder("ord-1");

        assertEquals(OrderStatus.confirmed, response.status());
        assertEquals(7, stock.getQuantity());
        verify(stockReplicaRepository).save(stock);
        verify(outboxRepository).save(any(OutboxEntity.class));
        verify(stockProductCache).evictByStockId("stk-1");
    }

    @Test
    @DisplayName("confirmOrder: deve lançar ConflictException quando pedido não está pending")
    void confirmOrder_notPending_throwsConflict() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        order.changeStatus(OrderStatus.confirmed);
        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> service.confirmOrder("ord-1"));
        verifyNoInteractions(outboxRepository, stockProductCache);
    }

    @Test
    @DisplayName("confirmOrder: deve lançar ConflictException quando janela de 3h expirou")
    void confirmOrder_expiredWindow_throwsConflict() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        ReflectionTestUtils.setField(order, "createdAt", Instant.now().minus(Duration.ofHours(4)));
        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> service.confirmOrder("ord-1"));
        verifyNoInteractions(outboxRepository, stockProductCache);
    }

    @Test
    @DisplayName("cancelOrder: deve cancelar pedido pending com sucesso")
    void cancelOrder_success() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderResponseDTO response = service.cancelOrder("ord-1");

        assertEquals(OrderStatus.canceled, response.status());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("cancelOrder: deve lançar ConflictException ao tentar cancelar pedido já confirmado")
    void cancelOrder_confirmed_throwsConflict() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        order.changeStatus(OrderStatus.confirmed);
        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> service.cancelOrder("ord-1"));
    }

    @Test
    @DisplayName("getOrderPerId: deve retornar pedido existente e lançar erro para id inválido ou inexistente")
    void getOrderPerId_successAndErrors() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        when(orderRepository.findById("ord-1")).thenReturn(Optional.of(order));
        when(orderRepository.findById("ord-404")).thenReturn(Optional.empty());

        OrderResponseDTO response = service.getOrderPerId("ord-1");
        assertEquals("ord-1", response.id());

        assertThrows(IllegalArgumentException.class, () -> service.getOrderPerId(" "));
        assertThrows(ResourceNotFoundException.class, () -> service.getOrderPerId("ord-404"));
    }

    @Test
    @DisplayName("getOrders: deve retornar página de pedidos")
    void getOrders_success() {
        OrderEntity order = pendingOrder("ord-1", "stk-1", 2);
        when(orderRepository.findAll(PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(order)));

        Page<OrderResponseDTO> page = service.getOrders();

        assertEquals(1, page.getTotalElements());
        assertEquals("ord-1", page.getContent().get(0).id());
    }

    private StockReplicaEntity activeStock(String id, String productId, int quantity) {
        return new StockReplicaEntity(id, productId, quantity, Instant.now(), null, true);
    }

    private ProductReplicaEntity activeProduct(String id) {
        return new ProductReplicaEntity(
                id, "Teclado Mecânico", "Switch blue", new BigDecimal("299.90"), Instant.now(), null, true);
    }

    private OrderEntity pendingOrder(String id, String stockId, int quantity) {
        OrderEntity order = new OrderEntity(stockId, "user-1", quantity);
        ReflectionTestUtils.setField(order, "id", id);
        return order;
    }
}
