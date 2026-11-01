package com.platform.analytics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface AnalyticsEventRepository extends JpaRepository<AnalyticsEvent, UUID> {

    long countByEventType(AnalyticsEventType eventType);

    long countByEventTypeAndCreatedAtAfter(AnalyticsEventType eventType, Instant since);
}
