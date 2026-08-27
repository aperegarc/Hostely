package com.platform.analytics;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AnalyticsService {

    private final AnalyticsEventRepository repository;

    public AnalyticsService(AnalyticsEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AnalyticsEventType type, UUID userId, UUID entityId, Map<String, Object> payload) {
        AnalyticsEvent event = new AnalyticsEvent();
        event.setEventType(type);
        event.setUserId(userId);
        event.setEntityId(entityId);
        event.setPayload(payload);
        repository.save(event);
    }

    public void record(AnalyticsEventType type, UUID userId, UUID entityId) {
        record(type, userId, entityId, Map.of());
    }
}
