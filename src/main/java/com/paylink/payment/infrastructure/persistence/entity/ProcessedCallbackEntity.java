package com.paylink.payment.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "processed_callbacks")
public class ProcessedCallbackEntity {

    @Id
    @Column(name = "event_id", nullable = false, length = 150)
    private String eventId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedCallbackEntity() {}

    public ProcessedCallbackEntity(String eventId, Instant processedAt) {
        this.eventId = eventId;
        this.processedAt = processedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}