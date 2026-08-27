package com.platform.reports;

import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import com.platform.leads.LeadUnlock;
import com.platform.matching.Match;
import com.platform.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "hostelry_reports")
public class HostelryReport {

    @Id
    @UuidGenerator
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unlock_id", nullable = false)
    private LeadUnlock unlock;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "distributor_id", nullable = false)
    private Distributor distributor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostelry_id", nullable = false)
    private Hostelry hostelry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private HostelryReportReason reason;

    @Column(length = 500)
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private HostelryReportStatus status = HostelryReportStatus.OPEN;

    @Column(name = "credits_spent", nullable = false)
    private int creditsSpent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    private User resolvedBy;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Match getMatch() {
        return match;
    }

    public void setMatch(Match match) {
        this.match = match;
    }

    public LeadUnlock getUnlock() {
        return unlock;
    }

    public void setUnlock(LeadUnlock unlock) {
        this.unlock = unlock;
    }

    public Distributor getDistributor() {
        return distributor;
    }

    public void setDistributor(Distributor distributor) {
        this.distributor = distributor;
    }

    public Hostelry getHostelry() {
        return hostelry;
    }

    public void setHostelry(Hostelry hostelry) {
        this.hostelry = hostelry;
    }

    public HostelryReportReason getReason() {
        return reason;
    }

    public void setReason(HostelryReportReason reason) {
        this.reason = reason;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public HostelryReportStatus getStatus() {
        return status;
    }

    public void setStatus(HostelryReportStatus status) {
        this.status = status;
    }

    public int getCreditsSpent() {
        return creditsSpent;
    }

    public void setCreditsSpent(int creditsSpent) {
        this.creditsSpent = creditsSpent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public User getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(User resolvedBy) {
        this.resolvedBy = resolvedBy;
    }
}
