package com.scholarmate.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "scholarships")
public class Scholarship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Used in page addresses, e.g. /scholarships/aicte-pragati-degree. */
    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 150)
    private String provider;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "provider_type", nullable = false, length = 20)
    private ProviderType providerType;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "amount_text", nullable = false, length = 400)
    private String amountText;

    /** Yearly rupees for sorting; null when the amount depends on fees or course. */
    @Column(name = "amount_value")
    private Long amountValue;

    @Column(name = "opens_on")
    private LocalDate opensOn;

    /** Null means the deadline has not been announced. */
    private LocalDate deadline;

    @Column(name = "apply_url", nullable = false, length = 500)
    private String applyUrl;

    @Column(name = "source_url", nullable = false, length = 500)
    private String sourceUrl;

    @Column(name = "only_for", length = 300)
    private String onlyFor;

    @Column(nullable = false)
    private boolean renewable;

    @Column(name = "renewal_notes", length = 500)
    private String renewalNotes;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "scholarship", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<ScholarshipRule> rules = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "scholarship_documents", joinColumns = @JoinColumn(name = "scholarship_id"))
    @OrderColumn(name = "position")
    @Column(name = "name", nullable = false, length = 200)
    @BatchSize(size = 100)
    private List<String> requiredDocuments = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** Replaces all rules, numbering them in the given order. */
    public void setRules(List<ScholarshipRule> newRules) {
        rules.clear();
        for (int i = 0; i < newRules.size(); i++) {
            ScholarshipRule rule = newRules.get(i);
            rule.attach(this, i);
            rules.add(rule);
        }
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public ProviderType getProviderType() { return providerType; }
    public void setProviderType(ProviderType providerType) { this.providerType = providerType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAmountText() { return amountText; }
    public void setAmountText(String amountText) { this.amountText = amountText; }
    public Long getAmountValue() { return amountValue; }
    public void setAmountValue(Long amountValue) { this.amountValue = amountValue; }
    public LocalDate getOpensOn() { return opensOn; }
    public void setOpensOn(LocalDate opensOn) { this.opensOn = opensOn; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getApplyUrl() { return applyUrl; }
    public void setApplyUrl(String applyUrl) { this.applyUrl = applyUrl; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getOnlyFor() { return onlyFor; }
    public void setOnlyFor(String onlyFor) { this.onlyFor = onlyFor; }
    public boolean isRenewable() { return renewable; }
    public void setRenewable(boolean renewable) { this.renewable = renewable; }
    public String getRenewalNotes() { return renewalNotes; }
    public void setRenewalNotes(String renewalNotes) { this.renewalNotes = renewalNotes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<ScholarshipRule> getRules() { return rules; }
    public List<String> getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(List<String> documents) {
        requiredDocuments.clear();
        requiredDocuments.addAll(documents);
    }
}
