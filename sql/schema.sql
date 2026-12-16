-- =====================================================================
-- Student Comprehensive Evaluation & Conduct Credit Management System
-- Schema script. WARNING: running this script DROPS and recreates every
-- table of evaluation_db. Use data.sql afterwards to load seed data.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS evaluation_db
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE evaluation_db;

DROP TABLE IF EXISTS review_record;
DROP TABLE IF EXISTS attachment;
DROP TABLE IF EXISTS application;
DROP TABLE IF EXISTS deduction;
DROP TABLE IF EXISTS base_score;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS class;
DROP TABLE IF EXISTS user;
DROP TABLE IF EXISTS major;
DROP TABLE IF EXISTS evaluation_term;

-- ---------------------------------------------------------------------
-- evaluation_term: an evaluation period (academic year + semester).
-- All applications, scores and rankings belong to a term.
-- ---------------------------------------------------------------------
CREATE TABLE evaluation_term (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    academic_year VARCHAR(9)  NOT NULL COMMENT 'e.g. 2026-2027',
    semester      TINYINT     NOT NULL COMMENT '1 or 2',
    is_active     TINYINT(1)  NOT NULL DEFAULT 0,
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_term (academic_year, semester)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- major: a department of study.
-- ---------------------------------------------------------------------
CREATE TABLE major (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    code VARCHAR(50)  NOT NULL UNIQUE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- user: every account. One role per user:
--   STUDENT / CLASS_REP / ADVISOR / ADMIN.
-- class_id is set AFTER classes exist (see ALTER below).
-- ---------------------------------------------------------------------
CREATE TABLE user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    real_name     VARCHAR(50)  NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    student_no    VARCHAR(20)  NULL,
    class_id      BIGINT       NULL,
    enabled       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user_class (class_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- class: belongs to a major; advisor_id and class_rep_id point at user.
-- ---------------------------------------------------------------------
CREATE TABLE class (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    major_id     BIGINT       NOT NULL,
    advisor_id   BIGINT       NULL,
    class_rep_id BIGINT       NULL,
    UNIQUE KEY uk_class (major_id, name),
    CONSTRAINT fk_class_major   FOREIGN KEY (major_id)     REFERENCES major (id),
    CONSTRAINT fk_class_advisor FOREIGN KEY (advisor_id)   REFERENCES user (id),
    CONSTRAINT fk_class_rep     FOREIGN KEY (class_rep_id) REFERENCES user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- user.class_id -> class.id (added after both tables exist: circular FK)
ALTER TABLE user
    ADD CONSTRAINT fk_user_class FOREIGN KEY (class_id) REFERENCES class (id);

-- ---------------------------------------------------------------------
-- category: bonus-point category for one term.
-- points_cap and weight live in the database and are edited by ADMIN.
-- ---------------------------------------------------------------------
CREATE TABLE category (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    term_id     BIGINT        NOT NULL,
    name        VARCHAR(100)  NOT NULL,
    description VARCHAR(500)  NULL,
    points_cap  DECIMAL(10, 2) NOT NULL,
    weight      DECIMAL(6, 4)  NOT NULL,
    sort_order  INT           NOT NULL DEFAULT 0,
    UNIQUE KEY uk_category (term_id, name),
    CONSTRAINT fk_category_term FOREIGN KEY (term_id) REFERENCES evaluation_term (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- application: a student's bonus-point application.
-- status: PENDING_FIRST, PENDING_SECOND, APPROVED, REJECTED, RETURNED
-- ---------------------------------------------------------------------
CREATE TABLE application (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id       BIGINT         NOT NULL,
    term_id          BIGINT         NOT NULL,
    category_id      BIGINT         NOT NULL,
    title            VARCHAR(200)   NOT NULL,
    description      VARCHAR(2000)  NULL,
    points_requested DECIMAL(10, 2) NOT NULL,
    points_approved  DECIMAL(10, 2) NULL COMMENT 'points confirmed by the advisor on approval',
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING_FIRST',
    created_at       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_app_status (status),
    KEY idx_app_student_term (student_id, term_id),
    CONSTRAINT fk_app_student  FOREIGN KEY (student_id)  REFERENCES user (id),
    CONSTRAINT fk_app_term     FOREIGN KEY (term_id)     REFERENCES evaluation_term (id),
    CONSTRAINT fk_app_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- attachment: one uploaded file of an application.
-- original_name = what the user uploaded; stored_name = random name on disk.
-- ---------------------------------------------------------------------
CREATE TABLE attachment (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT       NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    stored_name    VARCHAR(255) NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    size           BIGINT       NOT NULL,
    uploaded_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attach_app FOREIGN KEY (application_id) REFERENCES application (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- review_record: immutable history. One row per review action
-- (who, when, action, from/to status, comment).
-- ---------------------------------------------------------------------
CREATE TABLE review_record (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT       NOT NULL,
    reviewer_id    BIGINT       NOT NULL,
    from_status    VARCHAR(20)  NOT NULL,
    to_status      VARCHAR(20)  NOT NULL,
    action         VARCHAR(20)  NOT NULL COMMENT 'APPROVE, REJECT, RETURN',
    comment        VARCHAR(500) NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rr_app  FOREIGN KEY (application_id) REFERENCES application (id),
    CONSTRAINT fk_rr_user FOREIGN KEY (reviewer_id)    REFERENCES user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- base_score: one row per student per term (0-100).
-- ---------------------------------------------------------------------
CREATE TABLE base_score (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT        NOT NULL,
    term_id    BIGINT        NOT NULL,
    score      DECIMAL(5, 2) NOT NULL,
    entered_by BIGINT        NOT NULL,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_base (student_id, term_id),
    CONSTRAINT fk_base_student FOREIGN KEY (student_id) REFERENCES user (id),
    CONSTRAINT fk_base_term    FOREIGN KEY (term_id)    REFERENCES evaluation_term (id),
    CONSTRAINT fk_base_entered FOREIGN KEY (entered_by) REFERENCES user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- deduction: a conduct-credit deduction for a student in a term.
-- ---------------------------------------------------------------------
CREATE TABLE deduction (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT         NOT NULL,
    term_id    BIGINT         NOT NULL,
    amount     DECIMAL(10, 2) NOT NULL,
    reason     VARCHAR(500)   NOT NULL,
    entered_by BIGINT         NOT NULL,
    created_at DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ded_student FOREIGN KEY (student_id) REFERENCES user (id),
    CONSTRAINT fk_ded_term    FOREIGN KEY (term_id)    REFERENCES evaluation_term (id),
    CONSTRAINT fk_ded_entered FOREIGN KEY (entered_by) REFERENCES user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
