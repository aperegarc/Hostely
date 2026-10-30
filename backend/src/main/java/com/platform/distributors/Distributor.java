package com.platform.distributors;

import com.platform.catalog.Category;
import com.platform.catalog.EstablishmentType;
import com.platform.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "distributors")
public class Distributor {

    @Id
    @UuidGenerator
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName;

    @Column(name = "tax_id", length = 32)
    private String taxId;

    @Column(name = "contact_name", nullable = false, length = 200)
    private String contactName;

    @Column(nullable = false, length = 40)
    private String phone;

    @Column(nullable = false, length = 320)
    private String email;

    @Column(length = 300)
    private String address;

    @Column(length = 120)
    private String city;

    @Column(length = 120)
    private String province;

    @Column(name = "accepting_opportunities", nullable = false)
    private boolean acceptingOpportunities = true;

    @Column(name = "commercial_description", length = 1000)
    private String commercialDescription;

    /** Comma-separated {@link DayOfWeek} names, e.g. "MONDAY,THURSDAY". */
    @Column(name = "delivery_days", length = 64)
    private String deliveryDays;

    @Column(name = "min_order_euros")
    private Integer minOrderEuros;

    @Enumerated(EnumType.STRING)
    @Column(name = "lead_time", length = 16)
    private LeadTime leadTime;

    @Column(name = "catalog_pdf_storage_key", length = 80)
    private String catalogPdfStorageKey;

    @Column(name = "catalog_pdf_original_name", length = 255)
    private String catalogPdfOriginalName;

    @Column(name = "catalog_pdf_public", nullable = false)
    private boolean catalogPdfPublic = false;

    @Column(name = "intro_subject", length = 200)
    private String introSubject;

    @Column(name = "intro_body", columnDefinition = "text")
    private String introBody;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DistributorStatus status = DistributorStatus.ACTIVE;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "distributor_categories",
            joinColumns = @JoinColumn(name = "distributor_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "distributor_establishment_types",
            joinColumns = @JoinColumn(name = "distributor_id"),
            inverseJoinColumns = @JoinColumn(name = "establishment_type_id")
    )
    private Set<EstablishmentType> establishmentTypes = new HashSet<>();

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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public boolean isAcceptingOpportunities() {
        return acceptingOpportunities;
    }

    public void setAcceptingOpportunities(boolean acceptingOpportunities) {
        this.acceptingOpportunities = acceptingOpportunities;
    }

    public String getCommercialDescription() {
        return commercialDescription;
    }

    public void setCommercialDescription(String commercialDescription) {
        this.commercialDescription = commercialDescription;
    }

    public String getCatalogPdfStorageKey() {
        return catalogPdfStorageKey;
    }

    public void setCatalogPdfStorageKey(String catalogPdfStorageKey) {
        this.catalogPdfStorageKey = catalogPdfStorageKey;
    }

    public String getCatalogPdfOriginalName() {
        return catalogPdfOriginalName;
    }

    public void setCatalogPdfOriginalName(String catalogPdfOriginalName) {
        this.catalogPdfOriginalName = catalogPdfOriginalName;
    }

    public boolean isCatalogPdfPublic() {
        return catalogPdfPublic;
    }

    public void setCatalogPdfPublic(boolean catalogPdfPublic) {
        this.catalogPdfPublic = catalogPdfPublic;
    }

    public String getIntroSubject() {
        return introSubject;
    }

    public void setIntroSubject(String introSubject) {
        this.introSubject = introSubject;
    }

    public String getIntroBody() {
        return introBody;
    }

    public void setIntroBody(String introBody) {
        this.introBody = introBody;
    }

    public List<DayOfWeek> getDeliveryDays() {
        if (deliveryDays == null || deliveryDays.isBlank()) {
            return List.of();
        }
        return Arrays.stream(deliveryDays.split(",")).map(DayOfWeek::valueOf).sorted().toList();
    }

    public void setDeliveryDays(Collection<DayOfWeek> days) {
        this.deliveryDays = days == null || days.isEmpty()
                ? null
                : days.stream().distinct().sorted().map(DayOfWeek::name).collect(Collectors.joining(","));
    }

    public Integer getMinOrderEuros() {
        return minOrderEuros;
    }

    public void setMinOrderEuros(Integer minOrderEuros) {
        this.minOrderEuros = minOrderEuros;
    }

    public LeadTime getLeadTime() {
        return leadTime;
    }

    public void setLeadTime(LeadTime leadTime) {
        this.leadTime = leadTime;
    }

    public boolean hasCatalogPdf() {
        return catalogPdfStorageKey != null && !catalogPdfStorageKey.isBlank();
    }

    public DistributorStatus getStatus() {
        return status;
    }

    public void setStatus(DistributorStatus status) {
        this.status = status;
    }

    public Set<Category> getCategories() {
        return categories;
    }

    public Set<EstablishmentType> getEstablishmentTypes() {
        return establishmentTypes;
    }
}
