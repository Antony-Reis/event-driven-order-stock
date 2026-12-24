package com.antony.orders.infra.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.TextIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

import static com.antony.orders.infra.persistence.utils.Validation.requireNonNegative;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotBlank;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotNull;

@Document(collection = "products_replica", language = "portuguese")
public class ProductReplicaEntity {
    @Id
    private String id;

    @TextIndexed(weight = 2)
    private String name;

    @TextIndexed
    private String description;

    private BigDecimal price;

    private Instant createdAt;

    private Instant updatedAt;

    private Boolean active;

    // used by the persistence framework only
    protected ProductReplicaEntity() {
    }

    public ProductReplicaEntity(String id, String name, String description, BigDecimal price, Instant createdAt, Instant updatedAt, Boolean active) {
        this.id = requireNotBlank(id, "Id");
        this.name = requireNotBlank(name, "Name");
        this.description = requireNotBlank(description, "Description");
        this.price = requireNonNegative(price, "Price");
        this.createdAt = requireNotNull(createdAt, "Created at");
        this.updatedAt = updatedAt;
        this.active = requireNotNull(active, "Active");
    }

    // behaviors

    public void rename(String name) {
        this.name = requireNotBlank(name, "Name");
    }

    public void changeDescription(String description) {
        this.description = requireNotBlank(description, "Description");
    }

    public void changePrice(BigDecimal price) {
        this.price = requireNonNegative(price, "Price");
    }

    public void changeActive(boolean active) {
        this.active = active;
    }

    public void touch(Instant instant) {
        this.updatedAt = instant;
    }

    // getters

    public String getId() { return id; }

    public String getName() { return name; }

    public String getDescription() { return description; }

    public BigDecimal getPrice() { return price; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public Boolean getActive() { return active; }
}



