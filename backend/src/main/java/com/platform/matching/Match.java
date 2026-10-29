package com.platform.matching;

import com.platform.coverage.CoverageArea;
import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import com.platform.needs.Need;
import com.platform.needs.NeedStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostelry_id", nullable = false)
    private Hostelry hostelry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "distributor_id", nullable = false)
    private Distributor distributor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coverage_area_id")
    private CoverageArea coverageArea;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<MatchNeed> matchedNeeds = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MatchStatus status = MatchStatus.OPEN;

    @Column(name = "matched_on_location", nullable = false)
    private boolean matchedOnLocation = true;

    @Column(name = "matched_on_category", nullable = false)
    private boolean matchedOnCategory = true;

    @Column(name = "matched_on_establishment_type", nullable = false)
    private boolean matchedOnEstablishmentType = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "interest_reminder_sent_at")
    private Instant interestReminderSentAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private DealOutcome outcome;

    @Column(name = "outcome_at")
    private Instant outcomeAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Hostelry getHostelry() {
        return hostelry;
    }

    public void setHostelry(Hostelry hostelry) {
        this.hostelry = hostelry;
    }

    public Distributor getDistributor() {
        return distributor;
    }

    public void setDistributor(Distributor distributor) {
        this.distributor = distributor;
    }

    public CoverageArea getCoverageArea() {
        return coverageArea;
    }

    public void setCoverageArea(CoverageArea coverageArea) {
        this.coverageArea = coverageArea;
    }

    public Set<MatchNeed> getMatchedNeeds() {
        return matchedNeeds;
    }

    public List<Need> activeNeeds() {
        return matchedNeeds.stream()
                .map(MatchNeed::getNeed)
                .filter(need -> need.getStatus() == NeedStatus.ACTIVE)
                .sorted(Comparator.comparing(need -> need.getCategory().getName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public boolean hasActiveNeed() {
        return matchedNeeds.stream().anyMatch(item -> item.getNeed().isEffectivelyActive());
    }

    public MatchStatus getStatus() {
        return status;
    }

    public void setStatus(MatchStatus status) {
        this.status = status;
    }

    public boolean isMatchedOnLocation() {
        return matchedOnLocation;
    }

    public boolean isMatchedOnCategory() {
        return matchedOnCategory;
    }

    public boolean isMatchedOnEstablishmentType() {
        return matchedOnEstablishmentType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getInterestReminderSentAt() {
        return interestReminderSentAt;
    }

    public void setInterestReminderSentAt(Instant interestReminderSentAt) {
        this.interestReminderSentAt = interestReminderSentAt;
    }

    public DealOutcome getOutcome() {
        return outcome;
    }

    public Instant getOutcomeAt() {
        return outcomeAt;
    }

    public void recordOutcome(DealOutcome outcome) {
        this.outcome = outcome;
        this.outcomeAt = outcome == null ? null : Instant.now();
    }
}
