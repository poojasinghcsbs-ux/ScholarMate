-- Scholarships get the details students need to decide and apply, and their eligibility
-- rules move into their own table so the eligibility engine (phase 3) can check each one.
-- The scholarships table is still empty at this point, so it is rebuilt rather than altered.

ALTER TABLE student_profiles ADD COLUMN is_bpl BOOLEAN NULL;

ALTER TABLE scholarship_applications DROP CONSTRAINT fk_applications_scholarship;
DROP TABLE scholarships;

CREATE TABLE scholarships (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    slug          VARCHAR(120)  NOT NULL,
    title         VARCHAR(200)  NOT NULL,
    provider      VARCHAR(150)  NOT NULL,
    provider_type VARCHAR(20)   NOT NULL,
    description   VARCHAR(2000) NOT NULL,
    -- amount_text is what students read ("₹2,500 a month for boys ..."); amount_value is a
    -- yearly figure in rupees for sorting, empty when the amount depends on fees or course.
    amount_text   VARCHAR(400)  NOT NULL,
    amount_value  BIGINT        NULL,
    -- Empty opens_on: open now or not stated. Empty deadline: not announced yet.
    opens_on      DATE          NULL,
    deadline      DATE          NULL,
    apply_url     VARCHAR(500)  NOT NULL,
    -- The official page or guideline the rules and amount were checked against.
    source_url    VARCHAR(500)  NOT NULL,
    -- A condition no profile field can check, e.g. "wards of RPF personnel".
    only_for      VARCHAR(300)  NULL,
    renewable     BOOLEAN       NOT NULL DEFAULT FALSE,
    renewal_notes VARCHAR(500)  NULL,
    active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)   NOT NULL,
    updated_at    DATETIME(6)   NOT NULL,
    CONSTRAINT pk_scholarships PRIMARY KEY (id),
    CONSTRAINT uk_scholarships_slug UNIQUE (slug),
    CONSTRAINT ck_scholarships_provider_type CHECK (provider_type IN ('CENTRAL_GOVT', 'STATE_GOVT', 'PRIVATE')),
    CONSTRAINT ck_scholarships_amount CHECK (amount_value >= 0),
    CONSTRAINT ck_scholarships_dates CHECK (opens_on IS NULL OR deadline IS NULL OR opens_on <= deadline)
);

CREATE INDEX ix_scholarships_deadline ON scholarships (deadline);

ALTER TABLE scholarship_applications
    ADD CONSTRAINT fk_applications_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships (id);

-- One row per eligibility rule. rule_values is a JSON array of strings, e.g.
-- ["UNDERGRADUATE","POSTGRADUATE"] for IN, ["450000"] for LTE, ["true"] for BOOL.
CREATE TABLE scholarship_rules (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    scholarship_id BIGINT        NOT NULL,
    position       INT           NOT NULL,
    field          VARCHAR(30)   NOT NULL,
    operator       VARCHAR(10)   NOT NULL,
    rule_values    VARCHAR(1000) NOT NULL,
    label          VARCHAR(200)  NOT NULL,
    -- must_meet rules decide eligibility; the others only raise or lower the match score.
    must_meet      BOOLEAN       NOT NULL DEFAULT TRUE,
    weight         INT           NOT NULL DEFAULT 1,
    CONSTRAINT pk_scholarship_rules PRIMARY KEY (id),
    CONSTRAINT uk_scholarship_rules_position UNIQUE (scholarship_id, position),
    CONSTRAINT fk_scholarship_rules_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships (id) ON DELETE CASCADE,
    CONSTRAINT ck_scholarship_rules_operator CHECK (operator IN ('GTE', 'LTE', 'EQ', 'IN', 'NOT_IN', 'BOOL')),
    CONSTRAINT ck_scholarship_rules_weight CHECK (weight BETWEEN 0 AND 10)
);

CREATE TABLE scholarship_documents (
    scholarship_id BIGINT       NOT NULL,
    position       INT          NOT NULL,
    name           VARCHAR(200) NOT NULL,
    CONSTRAINT pk_scholarship_documents PRIMARY KEY (scholarship_id, position),
    CONSTRAINT fk_scholarship_documents_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships (id) ON DELETE CASCADE
);
