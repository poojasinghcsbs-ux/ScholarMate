-- Phase 5: in-app notifications, email settings, and renewal tracking.

-- What a student gets by email. In-app notifications are always on.
ALTER TABLE users ADD COLUMN email_deadline_reminders BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN email_new_matches BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN email_renewal_reminders BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN email_status_updates BOOLEAN NOT NULL DEFAULT TRUE;

-- dedupe_key names the event a notification is about ("deadline:12:7" is the 7-day reminder
-- for application 12). It is unique per user, so a reminder is never sent twice, even if the
-- daily job runs again or on two servers at once.
CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(20)  NOT NULL,
    title      VARCHAR(200) NOT NULL,
    body       VARCHAR(600) NOT NULL,
    link       VARCHAR(300) NULL,
    dedupe_key VARCHAR(150) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    read_at    DATETIME(6)  NULL,
    emailed_at DATETIME(6)  NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT uk_notifications_user_key UNIQUE (user_id, dedupe_key),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_notifications_type CHECK (type IN ('DEADLINE', 'NEW_MATCH', 'RENEWAL', 'STATUS'))
);
CREATE INDEX ix_notifications_user_created ON notifications (user_id, created_at);

-- Scholarships a student has already been told match them, so a match is announced once.
CREATE TABLE match_alerts (
    user_id        BIGINT      NOT NULL,
    scholarship_id BIGINT      NOT NULL,
    alerted_at     DATETIME(6) NOT NULL,
    CONSTRAINT pk_match_alerts PRIMARY KEY (user_id, scholarship_id),
    CONSTRAINT fk_match_alerts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_match_alerts_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships (id) ON DELETE CASCADE
);

-- One academic year's renewal of an awarded, renewable scholarship.
CREATE TABLE renewals (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    application_id BIGINT      NOT NULL,
    academic_year  VARCHAR(7)  NOT NULL,
    due_on         DATE        NOT NULL,
    status         VARCHAR(10) NOT NULL,
    renewed_on     DATE        NULL,
    created_at     DATETIME(6) NOT NULL,
    CONSTRAINT pk_renewals PRIMARY KEY (id),
    CONSTRAINT uk_renewals_application_year UNIQUE (application_id, academic_year),
    CONSTRAINT fk_renewals_application FOREIGN KEY (application_id)
        REFERENCES scholarship_applications (id) ON DELETE CASCADE,
    CONSTRAINT ck_renewals_status CHECK (status IN ('DUE', 'RENEWED', 'STOPPED'))
);
