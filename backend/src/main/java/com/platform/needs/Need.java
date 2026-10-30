package com.platform.needs;

import com.platform.catalog.Category;
import com.platform.hostelries.Hostelry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "needs")
public class Need {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostelry_id", nullable = false)
    private Hostelry hostelry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NeedStatus status = NeedStatus.DRAFT;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private NeedUrgency urgency;

    @Enumerated(EnumType.STRING)
    @Column(name = "monthly_spend", length = 32)
    private MonthlySpend monthlySpend;

    @Enumerated(EnumType.STRING)
    @Column(name = "switch_reason", length = 32)
    private SwitchReason switchReason;

    @Column(name = "volume_amount")
    private Integer volumeAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "volume_unit", length = 16)
    private VolumeUnit volumeUnit;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_frequency", length = 16)
    private DeliveryFrequency deliveryFrequency;

    @Column(length = 300)
    private String products;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public NeedStatus getStatus() {
        return status;
    }

    public void setStatus(NeedStatus status) {
        this.status = status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public NeedUrgency getUrgency() {
        return urgency;
    }

    public void setUrgency(NeedUrgency urgency) {
        this.urgency = urgency;
    }

    public MonthlySpend getMonthlySpend() {
        return monthlySpend;
    }

    public void setMonthlySpend(MonthlySpend monthlySpend) {
        this.monthlySpend = monthlySpend;
    }

    public SwitchReason getSwitchReason() {
        return switchReason;
    }

    public void setSwitchReason(SwitchReason switchReason) {
        this.switchReason = switchReason;
    }

    public Integer getVolumeAmount() {
        return volumeAmount;
    }

    public VolumeUnit getVolumeUnit() {
        return volumeUnit;
    }

    public void setVolume(Integer amount, VolumeUnit unit) {
        this.volumeAmount = amount;
        this.volumeUnit = unit;
    }

    public DeliveryFrequency getDeliveryFrequency() {
        return deliveryFrequency;
    }

    public void setDeliveryFrequency(DeliveryFrequency deliveryFrequency) {
        this.deliveryFrequency = deliveryFrequency;
    }

    public String getProducts() {
        return products;
    }

    public void setProducts(String products) {
        this.products = products;
    }

    public boolean isEffectivelyActive() {
        if (status != NeedStatus.ACTIVE) {
            return false;
        }
        return expiresAt == null || expiresAt.isAfter(Instant.now());
    }
}
