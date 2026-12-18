package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * The details scholarship rules are checked against. Every field is optional: a missing value
 * makes a rule "unknown" rather than failed, so a half-filled profile still gets results.
 */
@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // Personal
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private SocialCategory category;

    @Column(name = "domicile_state", length = 60)
    private String domicileState;

    @Column(name = "has_disability")
    private Boolean hasDisability;

    @Column(name = "is_minority")
    private Boolean minority;

    // Academic
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "education_level", length = 20)
    private EducationLevel educationLevel;

    @Column(length = 120)
    private String course;

    @Column(length = 200)
    private String institution;

    @Column(name = "year_of_study")
    private Integer yearOfStudy;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(name = "class10_percentage", precision = 5, scale = 2)
    private BigDecimal class10Percentage;

    @Column(name = "class12_percentage", precision = 5, scale = 2)
    private BigDecimal class12Percentage;

    // Financial
    /** Holds a Below Poverty Line (BPL) card. */
    @Column(name = "is_bpl")
    private Boolean bpl;

    /** Whole rupees per year, all sources, as on the income certificate. */
    @Column(name = "annual_family_income")
    private Long annualFamilyIncome;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected StudentProfile() {
    }

    public StudentProfile(User user) {
        this.user = user;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public SocialCategory getCategory() { return category; }
    public void setCategory(SocialCategory category) { this.category = category; }
    public String getDomicileState() { return domicileState; }
    public void setDomicileState(String domicileState) { this.domicileState = domicileState; }
    public Boolean getHasDisability() { return hasDisability; }
    public void setHasDisability(Boolean hasDisability) { this.hasDisability = hasDisability; }
    public Boolean getMinority() { return minority; }
    public void setMinority(Boolean minority) { this.minority = minority; }
    public EducationLevel getEducationLevel() { return educationLevel; }
    public void setEducationLevel(EducationLevel educationLevel) { this.educationLevel = educationLevel; }
    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = course; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public void setYearOfStudy(Integer yearOfStudy) { this.yearOfStudy = yearOfStudy; }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
    public BigDecimal getClass10Percentage() { return class10Percentage; }
    public void setClass10Percentage(BigDecimal class10Percentage) { this.class10Percentage = class10Percentage; }
    public BigDecimal getClass12Percentage() { return class12Percentage; }
    public void setClass12Percentage(BigDecimal class12Percentage) { this.class12Percentage = class12Percentage; }
    public Long getAnnualFamilyIncome() { return annualFamilyIncome; }
    public void setAnnualFamilyIncome(Long annualFamilyIncome) { this.annualFamilyIncome = annualFamilyIncome; }
    public Boolean getBpl() { return bpl; }
    public void setBpl(Boolean bpl) { this.bpl = bpl; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
