package com.antony.orders.infra.persistence.entity;

import com.antony.orders.infra.persistence.utils.AggregateType;
import com.antony.orders.infra.persistence.utils.EventType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import static com.antony.orders.infra.persistence.utils.Validation.requireNotBlank;
import static com.antony.orders.infra.persistence.utils.Validation.requireNotNull;

@Document(collection = "outbox")
public class OutboxEntity {
    @Id
    private String id;

    private AggregateType aggregateType;

    private String aggregateId;

    private EventType type;

    private String body;

    // used by the persistence framework only
    protected OutboxEntity() {
    }

    public OutboxEntity(AggregateType aggregateType, String aggregateId, EventType type, String body) {
        this.aggregateType = requireNotNull(aggregateType, "Aggregate type");
        this.aggregateId = requireNotBlank(aggregateId, "Aggregate id");
        this.type = requireNotNull(type, "Type");
        this.body = requireNotBlank(body, "Body");
    }

    public static OutboxEntity create(AggregateType aggregateType, String aggregateId, EventType type, String body) {
        return new OutboxEntity(aggregateType, aggregateId, type, body);
    }

    // getters

    public String getId() { return id; }

    public AggregateType getAggregateType() { return aggregateType; }

    public String getAggregateId() { return aggregateId; }

    public EventType getType() { return type; }

    public String getBody() { return body; }
}


