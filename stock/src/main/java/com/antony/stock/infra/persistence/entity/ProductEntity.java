package com.antony.stock.infra.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

import static com.antony.stock.infra.persistence.utils.Validation.requireNonNegative;
import static com.antony.stock.infra.persistence.utils.Validation.requireNotBlank;

@Document
public class ProductEntity {
    @Id
    private String id;

    private String name;

    private String description;

    private BigDecimal price;

    private Instant createdAt;

    private Instant updatedAt;

    private Boolean active;

    // used by the persistence framework only
    protected ProductEntity() {
    }

    public ProductEntity(String name, String description, BigDecimal price) {
        this.name = requireNotBlank(name, "Name");
        this.description = requireNotBlank(description, "Description");
        this.price = requireNonNegative(price, "Price");
        this.createdAt = Instant.now();
        this.active = true;
    }

    // behaviors

    public void rename(String name) {
        this.name = requireNotBlank(name, "Name");
        touch();
    }

    public void changeDescription(String description) {
        this.description = requireNotBlank(description, "Description");
        touch();
    }

    public void changePrice(BigDecimal price) {
        this.price = requireNonNegative(price, "Price");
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

    public String getName() { return name; }

    public String getDescription() { return description; }

    public BigDecimal getPrice() { return price; }

    public Instant getCreatedAt() { return createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }

    public Boolean getActive() { return active; }
}

