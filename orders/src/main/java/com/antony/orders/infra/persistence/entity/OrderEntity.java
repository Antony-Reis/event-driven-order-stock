package com.antony.orders.infra.persistence.entity;

import com.antony.orders.infra.persistence.utils.OrderStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

import static com.antony.orders.infra.persistence.utils.Validation.requireNotBlank;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotNull;
import static com.antony.orders.infra.persistence.utils.Validation.requirePositive;

@Document(collection = "orders")
public class OrderEntity {
    @Id
    private String id;

    private String stockId;

    private String userId;

    private Integer quantity;

    private Instant createdAt;

    private OrderStatus status;

    // used by the persistence framework only
    protected OrderEntity() {
    }

    public OrderEntity(String stockId, String userId, Integer quantity) {
        this.stockId = requireNotBlank(stockId, "Stock id");
        this.userId = requireNotBlank(userId, "User id");
        this.quantity = requirePositive(requireNotNull(quantity, "Quantity"), "Quantity");
        this.createdAt = Instant.now();
        this.status = OrderStatus.pending;
    }

    // behaviors

    public void changeStatus(OrderStatus status) {
        this.status = requireNotNull(status, "Status");
    }

    // getters

    public String getId() { return id; }

    public String getStockId() { return stockId; }

    public String getUserId() { return userId; }

    public Integer getQuantity() { return quantity; }

    public Instant getCreatedAt() { return createdAt; }

    public OrderStatus getStatus() { return status; }
}

