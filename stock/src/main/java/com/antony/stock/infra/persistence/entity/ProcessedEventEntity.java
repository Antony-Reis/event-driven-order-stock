package com.antony.stock.infra.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

import static com.antony.stock.infra.persistence.utils.Validation.requireNotBlank;

@Document(collection = "processed_events")
public class ProcessedEventEntity {
    @Id
    private String eventId;

    @Indexed(expireAfter = "7d")
    private Instant processedAt;

    // used by the persistence framework only
    protected ProcessedEventEntity() {
    }

    public ProcessedEventEntity(String eventId) {
        this.eventId = requireNotBlank(eventId, "Event id");
        this.processedAt = Instant.now();
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
