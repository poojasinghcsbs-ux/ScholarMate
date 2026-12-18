-- ScholarMate schema, version 1: accounts, student profiles, scholarships, applications.
-- Never edit a migration after it has been merged to main. Add a new V2__..., V3__... file instead.

CREATE TABLE users (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    full_name             VARCHAR(100) NOT NULL,
    email                 VARCHAR(150) NOT NULL,
    password              VARCHAR(255) NOT NULL,
    role                  VARCHAR(20)  NOT NULL DEFAULT 'STUDENT',
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          DATETIME(6)  NULL,
    created_at            DATETIME(6)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('STUDENT', 'ADMIN'))
);

CREATE TABLE student_profiles (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    user_id              BIGINT       NOT NULL,
    gender               VARCHAR(20)  NULL,
    category             VARCHAR(20)  NULL,
    domicile_state       VARCHAR(60)  NULL,
    has_disability       BOOLEAN      NULL,
    is_minority          BOOLEAN      NULL,
    education_level      VARCHAR(20)  NULL,
    course               VARCHAR(120) NULL,
    institution          VARCHAR(200) NULL,
    year_of_study        INT          NULL,
    cgpa                 DECIMAL(4,2) NULL,
    class10_percentage   DECIMAL(5,2) NULL,
    class12_percentage   DECIMAL(5,2) NULL,
    annual_family_income BIGINT       NULL,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    CONSTRAINT pk_student_profiles PRIMARY KEY (id),
    CONSTRAINT uk_student_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_student_profiles_year CHECK (year_of_study BETWEEN 1 AND 6),
    CONSTRAINT ck_student_profiles_cgpa CHECK (cgpa BETWEEN 0 AND 10),
    CONSTRAINT ck_student_profiles_class10 CHECK (class10_percentage BETWEEN 0 AND 100),
    CONSTRAINT ck_student_profiles_class12 CHECK (class12_percentage BETWEEN 0 AND 100),
    CONSTRAINT ck_student_profiles_income CHECK (annual_family_income >= 0)
);

-- Reshaped in phase 2 (rules, documents, renewals, official sources).
CREATE TABLE scholarships (
    id                        BIGINT        NOT NULL AUTO_INCREMENT,
    title                     VARCHAR(255)  NOT NULL,
    provider                  VARCHAR(255)  NOT NULL,
    description               VARCHAR(3000) NULL,
    eligibility_criteria      VARCHAR(3000) NULL,
    amount                    DECIMAL(12,2) NULL,
    deadline                  DATE          NULL,
    official_application_link VARCHAR(500)  NULL,
    education_level           VARCHAR(50)   NULL,
    category                  VARCHAR(50)   NULL,
    max_family_income         DECIMAL(12,2) NULL,
    active                    BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_scholarships PRIMARY KEY (id)
);

CREATE TABLE scholarship_applications (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    student_id     BIGINT        NOT NULL,
    scholarship_id BIGINT        NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    applied_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NULL,
    notes          VARCHAR(1000) NULL,
    CONSTRAINT pk_scholarship_applications PRIMARY KEY (id),
    CONSTRAINT uk_applications_student_scholarship UNIQUE (student_id, scholarship_id),
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships (id)
);

CREATE INDEX ix_scholarships_deadline ON scholarships (deadline);
