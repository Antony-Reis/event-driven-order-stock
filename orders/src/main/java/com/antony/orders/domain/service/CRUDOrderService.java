package com.antony.orders.domain.service;

import com.antony.orders.exception.ConflictException;
import com.antony.orders.exception.ResourceNotFoundException;
import com.antony.orders.domain.service.dto.OrderRequestDTO;
import com.antony.orders.domain.service.dto.OrderResponseDTO;
import com.antony.orders.domain.service.dto.OrderUpdateRequestDTO;
import com.antony.orders.domain.service.interfaces.CRUDOrderServiceInterface;
import com.antony.orders.infra.cache.StockProductCache;
import com.antony.orders.infra.persistence.entity.OrderEntity;
import com.antony.orders.infra.persistence.entity.OutboxEntity;
import com.antony.orders.infra.persistence.entity.ProductReplicaEntity;
import com.antony.orders.infra.persistence.entity.StockReplicaEntity;
import com.antony.orders.infra.persistence.repository.OrderRepository;
import com.antony.orders.infra.persistence.repository.OutboxRepository;
import com.antony.orders.infra.persistence.repository.ProductReplicaRepository;
import com.antony.orders.infra.persistence.repository.StockReplicaRepository;
import com.antony.orders.infra.persistence.utils.AggregateType;
import com.antony.orders.infra.persistence.utils.EventType;
import com.antony.orders.infra.persistence.utils.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class CRUDOrderService implements CRUDOrderServiceInterface {
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final Duration CONFIRMATION_WINDOW = Duration.ofHours(3);

    private final OrderRepository orderRepository;
    private final StockReplicaRepository stockReplicaRepository;
    private final ProductReplicaRepository productReplicaRepository;
    private final OutboxRepository outboxRepository;
    private final StockProductCache stockProductCache;
    private final ObjectMapper objectMapper;

    public CRUDOrderService(OrderRepository orderRepository,
                            StockReplicaRepository stockReplicaRepository,
                            ProductReplicaRepository productReplicaRepository,
                            OutboxRepository outboxRepository,
                            StockProductCache stockProductCache,
                            ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.stockReplicaRepository = stockReplicaRepository;
        this.productReplicaRepository = productReplicaRepository;
        this.outboxRepository = outboxRepository;
        this.stockProductCache = stockProductCache;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public OrderResponseDTO createOrder(OrderRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        OrderEntity orderEntity = body.toEntity();
        StockReplicaEntity stock = findActiveStockOrThrow(orderEntity.getStockId());
        if (orderEntity.getQuantity() > stock.getQuantity()) {
            throw new ConflictException("Insufficient stock for id: " + orderEntity.getStockId());
        }
        OrderEntity saved = orderRepository.save(orderEntity);
        return new OrderResponseDTO(saved);
    }

    @Override
    @Transactional
    public OrderResponseDTO updateOrder(String id, OrderUpdateRequestDTO body) {
        if (body == null) {
            throw new IllegalArgumentException("Request body must not be null");
        }
        OrderEntity order = findByIdOrThrow(id);
        Optional<OrderStatus> newStatus = Optional.ofNullable(body.status());

        if (newStatus.isPresent()) {
            OrderStatus status = newStatus.get();
            if (status == OrderStatus.confirmed) {
                return confirmOrder(id);
            }
            if (status == OrderStatus.canceled) {
                return cancelOrder(id);
            }
            order.changeStatus(status);
        }

        OrderEntity saved = orderRepository.save(order);
        return new OrderResponseDTO(saved);
    }

    @Override
    @Transactional
    public OrderResponseDTO deleteOrder(String id) {
        return cancelOrder(id);
    }

    @Override
    @Transactional
    public OrderResponseDTO confirmOrder(String id) {
        OrderEntity order = findByIdOrThrow(id);

        if (order.getStatus() != OrderStatus.pending) {
            throw new ConflictException("Only pending orders can be confirmed. Current status: " + order.getStatus());
        }
        if (isConfirmationExpired(order)) {
            throw new ConflictException("Order confirmation window expired (3 hours limit)");
        }

        StockReplicaEntity stock = findActiveStockOrThrow(order.getStockId());
        stock.decreaseQuantity(order.getQuantity());
        stockReplicaRepository.save(stock);

        order.changeStatus(OrderStatus.confirmed);
        OrderEntity saved = orderRepository.save(order);
        OrderResponseDTO response = new OrderResponseDTO(saved);

        saveOutbox(saved.getId(), EventType.order_confirmed, response);
        stockProductCache.evictByStockId(order.getStockId());
        return response;
    }

    @Override
    @Transactional
    public OrderResponseDTO cancelOrder(String id) {
        OrderEntity order = findByIdOrThrow(id);

        if (order.getStatus() == OrderStatus.confirmed) {
            throw new ConflictException("Confirmed orders cannot be canceled");
        }
        if (order.getStatus() == OrderStatus.canceled) {
            throw new ConflictException("Order is already canceled");
        }

        order.changeStatus(OrderStatus.canceled);
        OrderEntity saved = orderRepository.save(order);
        return new OrderResponseDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponseDTO> getOrders() {
        return orderRepository.findAll(PageRequest.of(0, DEFAULT_PAGE_SIZE))
                .map(OrderResponseDTO::new);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponseDTO getOrderPerId(String id) {
        return new OrderResponseDTO(findByIdOrThrow(id));
    }

    private boolean isConfirmationExpired(OrderEntity order) {
        return Instant.now().isAfter(order.getCreatedAt().plus(CONFIRMATION_WINDOW));
    }

    private OrderEntity findByIdOrThrow(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Order id must not be null or empty");
        }
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    private StockReplicaEntity findActiveStockOrThrow(String stockId) {
        StockReplicaEntity stock = stockReplicaRepository.findById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock not found: " + stockId));
        if (!Boolean.TRUE.equals(stock.getActive())) {
            throw new ConflictException("Stock is inactive: " + stockId);
        }
        ProductReplicaEntity product = productReplicaRepository.findById(stock.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + stock.getProductId()));
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new ConflictException("Product is inactive: " + stock.getProductId());
        }
        return stock;
    }

    private void saveOutbox(String aggregateId, EventType eventType, OrderResponseDTO payload) {
        String json = objectMapper.writeValueAsString(payload);
        OutboxEntity outbox = new OutboxEntity(AggregateType.order, aggregateId, eventType, json);
        outboxRepository.save(outbox);
    }
}
