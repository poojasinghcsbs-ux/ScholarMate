-- Phase 4: students track applications they make on official portals, keep a checklist of
-- the documents each one needs, and store those documents privately.

-- New statuses for a tracked application.
UPDATE scholarship_applications SET status = CASE status
    WHEN 'PENDING' THEN 'PLANNED'
    WHEN 'SUBMITTED' THEN 'APPLIED'
    WHEN 'APPROVED' THEN 'AWARDED'
    WHEN 'REJECTED' THEN 'NOT_SELECTED'
    ELSE status
END;

-- applied_at was really "added to the tracker". The date the student applied is new.
ALTER TABLE scholarship_applications RENAME COLUMN applied_at TO created_at;
ALTER TABLE scholarship_applications ADD COLUMN applied_on DATE NULL;
-- The application number the official portal gives, e.g. an NSP application ID.
ALTER TABLE scholarship_applications ADD COLUMN reference_number VARCHAR(100) NULL;
ALTER TABLE scholarship_applications ADD CONSTRAINT ck_applications_status
    CHECK (status IN ('PLANNED', 'APPLIED', 'UNDER_REVIEW', 'AWARDED', 'NOT_SELECTED', 'WITHDRAWN'));

-- Every status change: what it was, what it became, who changed it and when.
CREATE TABLE application_status_history (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    application_id BIGINT      NOT NULL,
    from_status    VARCHAR(20) NULL,
    to_status      VARCHAR(20) NOT NULL,
    changed_by     BIGINT      NULL,
    changed_at     DATETIME(6) NOT NULL,
    CONSTRAINT pk_application_status_history PRIMARY KEY (id),
    CONSTRAINT fk_status_history_application FOREIGN KEY (application_id)
        REFERENCES scholarship_applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_status_history_user FOREIGN KEY (changed_by) REFERENCES users (id) ON DELETE SET NULL
);
CREATE INDEX ix_status_history_application ON application_status_history (application_id);

INSERT INTO application_status_history (application_id, from_status, to_status, changed_by, changed_at)
SELECT a.id, NULL, a.status, p.user_id, a.created_at
FROM scholarship_applications a
JOIN student_profiles p ON p.id = a.student_id;

-- A student's documents. Files live outside the database under a random storage key;
-- the original file name is kept only to show it back.
CREATE TABLE student_documents (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    student_id        BIGINT       NOT NULL,
    title             VARCHAR(120) NOT NULL,
    original_filename VARCHAR(200) NOT NULL,
    content_type      VARCHAR(50)  NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    storage_key       VARCHAR(64)  NOT NULL,
    uploaded_at       DATETIME(6)  NOT NULL,
    CONSTRAINT pk_student_documents PRIMARY KEY (id),
    CONSTRAINT uk_student_documents_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_student_documents_student FOREIGN KEY (student_id)
        REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT ck_student_documents_type CHECK (content_type IN ('application/pdf', 'image/jpeg', 'image/png'))
);
CREATE INDEX ix_student_documents_student ON student_documents (student_id);

-- One application's copy of its scholarship's document list, which the student ticks off.
CREATE TABLE application_checklist_items (
    application_id BIGINT       NOT NULL,
    position       INT          NOT NULL,
    name           VARCHAR(200) NOT NULL,
    ready          BOOLEAN      NOT NULL DEFAULT FALSE,
    document_id    BIGINT       NULL,
    CONSTRAINT pk_application_checklist_items PRIMARY KEY (application_id, position),
    CONSTRAINT fk_checklist_application FOREIGN KEY (application_id)
        REFERENCES scholarship_applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_checklist_document FOREIGN KEY (document_id)
        REFERENCES student_documents (id) ON DELETE SET NULL
);

INSERT INTO application_checklist_items (application_id, position, name, ready)
SELECT a.id, d.position, d.name, FALSE
FROM scholarship_applications a
JOIN scholarship_documents d ON d.scholarship_id = a.scholarship_id;
