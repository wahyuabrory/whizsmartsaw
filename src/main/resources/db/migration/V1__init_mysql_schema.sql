-- V1__init_mysql_schema.sql
-- Skema MySQL 8.x (InnoDB, utf8mb4) untuk SPK Evaluasi Kepuasan Pelanggan Hotel Grand Whiz Poins Simatupang
-- Terdiri atas 10 tabel inti sesuai rancangan ERD Gambar 4.9 dan Tabel 4.17

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role ENUM('ADMIN', 'MANAGER') NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE evaluation_periods (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period_code VARCHAR(40) NOT NULL UNIQUE,
    period_name VARCHAR(150) NOT NULL,
    start_date DATE NULL,
    end_date DATE NULL,
    status ENUM('DRAFT', 'FINAL') NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE service_units (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(16) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE servqual_criteria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(8) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    attribute_type ENUM('BENEFIT') NOT NULL DEFAULT 'BENEFIT',
    description TEXT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE questionnaire_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_unit_id BIGINT NOT NULL,
    criteria_id BIGINT NOT NULL,
    item_code VARCHAR(16) NOT NULL UNIQUE,
    aspect_statement TEXT NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uq_qitem_unit_criteria (service_unit_id, criteria_id),
    CONSTRAINT fk_qitem_unit FOREIGN KEY (service_unit_id) REFERENCES service_units(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_qitem_criteria FOREIGN KEY (criteria_id) REFERENCES servqual_criteria(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE period_weights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period_id BIGINT NOT NULL,
    criteria_id BIGINT NOT NULL,
    raw_weight INT NOT NULL,
    normalized_weight DECIMAL(10,6) NOT NULL,
    CONSTRAINT chk_pw_raw_weight CHECK (raw_weight BETWEEN 1 AND 100),
    UNIQUE KEY uq_pw_period_criteria (period_id, criteria_id),
    CONSTRAINT fk_pw_period FOREIGN KEY (period_id) REFERENCES evaluation_periods(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_pw_criteria FOREIGN KEY (criteria_id) REFERENCES servqual_criteria(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE survey_respondents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period_id BIGINT NOT NULL,
    respondent_code VARCHAR(40) NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source_type ENUM('MANUAL', 'CSV', 'XLSX') NOT NULL DEFAULT 'MANUAL',
    UNIQUE KEY uq_resp_period_code (period_id, respondent_code),
    CONSTRAINT fk_resp_period FOREIGN KEY (period_id) REFERENCES evaluation_periods(id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE survey_scores (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    respondent_id BIGINT NOT NULL,
    service_unit_id BIGINT NOT NULL,
    criteria_id BIGINT NOT NULL,
    score TINYINT NOT NULL,
    CONSTRAINT chk_survey_score CHECK (score BETWEEN 1 AND 5),
    UNIQUE KEY uq_score_resp_unit_criteria (respondent_id, service_unit_id, criteria_id),
    CONSTRAINT fk_score_respondent FOREIGN KEY (respondent_id) REFERENCES survey_respondents(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_score_unit FOREIGN KEY (service_unit_id) REFERENCES service_units(id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_score_criteria FOREIGN KEY (criteria_id) REFERENCES servqual_criteria(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE saw_calculation_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period_id BIGINT NOT NULL,
    executed_by BIGINT NOT NULL,
    executed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_official TINYINT(1) NOT NULL DEFAULT 0,
    notes TEXT NULL,
    INDEX idx_run_period_official (period_id, is_official, executed_at),
    CONSTRAINT fk_run_period FOREIGN KEY (period_id) REFERENCES evaluation_periods(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_run_user FOREIGN KEY (executed_by) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE saw_calculation_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id BIGINT NOT NULL,
    service_unit_id BIGINT NOT NULL,
    unit_name_snapshot VARCHAR(150) NOT NULL,
    respondent_count INT NOT NULL,
    avg_c1 DECIMAL(10,6) NOT NULL,
    avg_c2 DECIMAL(10,6) NOT NULL,
    avg_c3 DECIMAL(10,6) NOT NULL,
    avg_c4 DECIMAL(10,6) NOT NULL,
    avg_c5 DECIMAL(10,6) NOT NULL,
    norm_c1 DECIMAL(10,6) NOT NULL,
    norm_c2 DECIMAL(10,6) NOT NULL,
    norm_c3 DECIMAL(10,6) NOT NULL,
    norm_c4 DECIMAL(10,6) NOT NULL,
    norm_c5 DECIMAL(10,6) NOT NULL,
    preference_score DECIMAL(10,6) NOT NULL,
    rank_position INT NOT NULL,
    quality_category VARCHAR(40) NOT NULL,
    weakest_criteria_code VARCHAR(8) NOT NULL,
    UNIQUE KEY uq_detail_run_unit (run_id, service_unit_id),
    CONSTRAINT fk_detail_run FOREIGN KEY (run_id) REFERENCES saw_calculation_runs(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_detail_unit FOREIGN KEY (service_unit_id) REFERENCES service_units(id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
