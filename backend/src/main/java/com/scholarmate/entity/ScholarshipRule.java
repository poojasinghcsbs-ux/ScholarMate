package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

/** One eligibility rule of a scholarship, e.g. "Family income up to ₹2,50,000 a year". */
@Entity
@Table(name = "scholarship_rules")
public class ScholarshipRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scholarship_id", nullable = false)
    private Scholarship scholarship;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private RuleField field;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private RuleOperator operator;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "rule_values", nullable = false, length = 1000)
    private List<String> values;

    /** Plain-language text shown to students. */
    @Column(nullable = false, length = 200)
    private String label;

    /** Must-meet rules decide eligibility; the others only change the match score. */
    @Column(name = "must_meet", nullable = false)
    private boolean mustMeet = true;

    @Column(nullable = false)
    private int weight = 1;

    protected ScholarshipRule() {
    }

    public ScholarshipRule(RuleField field, RuleOperator operator, List<String> values, String label) {
        this.field = field;
        this.operator = operator;
        this.values = List.copyOf(values);
        this.label = label;
    }

    void attach(Scholarship scholarship, int position) {
        this.scholarship = scholarship;
        this.position = position;
    }

    public Long getId() { return id; }
    public Scholarship getScholarship() { return scholarship; }
    public int getPosition() { return position; }
    public RuleField getField() { return field; }
    public RuleOperator getOperator() { return operator; }
    public List<String> getValues() { return values; }
    public String getLabel() { return label; }
    public boolean isMustMeet() { return mustMeet; }
    public void setMustMeet(boolean mustMeet) { this.mustMeet = mustMeet; }
    public int getWeight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }
}
