package com.antony.orders.infra.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

import static com.antony.orders.infra.persistence.utils.Validation.requireNonNegative;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotBlank;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotNull;
import static com.antony.orders.infra.persistence.utils.Validation.requirePositive;

@Document(collection = "stock_replica")
public class StockReplicaEntity {
    @Id
    private String id;

    private String productId;

    private Integer quantity;

    private Instant createdAt;

    private Instant updatedAt;

    private Boolean active;

    // used by the persistence framework only
    protected StockReplicaEntity() {
    }

    public StockReplicaEntity(String id, String productId, Integer quantity, Instant createdAt, Instant updatedAt, Boolean active) {
        this.id = requireNotBlank(id, "Id");
        this.productId = requireNotBlank(productId, "Product id");
        this.quantity = requireNonNegative(quantity, "Quantity");
        this.createdAt = requireNotNull(createdAt, "Created at");
        this.updatedAt = updatedAt;
        this.active = requireNotNull(active, "Active");
    }

    // behaviors

    public void increaseQuantity(int amount) {
        this.quantity += requirePositive(amount, "Amount");
        touch();
    }

    public void decreaseQuantity(int amount) {
        requirePositive(amount, "Amount");
        if (amount > this.quantity) {
            throw new IllegalArgumentException("Insufficient stock quantity");
        }
        this.quantity -= amount;
        touch();
    }

    public void changeQuantity(Integer quantity) {
        this.quantity = requireNonNegative(quantity, "Quantity");
        touch();
    }

    public void changeActive(boolean active) {
        this.active = active;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    // getters

    public String getId() { return id; }

    public String getProductId() { return productId; }

    public Integer getQuantity() { return quantity; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public Boolean getActive() { return active; }
}



