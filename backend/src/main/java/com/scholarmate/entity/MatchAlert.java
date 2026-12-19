package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/** Records that a student was told a scholarship matches them, so it is announced only once. */
@Entity
@Table(name = "match_alerts")
public class MatchAlert {

    @Embeddable
    public record Key(@Column(name = "user_id") Long userId, @Column(name = "scholarship_id") Long scholarshipId)
            implements Serializable {
    }

    @EmbeddedId
    private Key id;

    @Column(name = "alerted_at", nullable = false)
    private Instant alertedAt;

    protected MatchAlert() {
    }

    public MatchAlert(Long userId, Long scholarshipId, Instant alertedAt) {
        this.id = new Key(userId, scholarshipId);
        this.alertedAt = alertedAt;
    }

    public Key getId() { return id; }
}
