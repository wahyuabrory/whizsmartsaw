-- V3__flexible_criteria_and_default_weights.sql
-- Migrasi Iterasi 2 (EV-02 & EV-03):
-- 1) Mendukung kriteria dinamis >= 2 dengan tipe BENEFIT / COST, default_weight, status aktif, dan urutan tampil
-- 2) Menyimpan snapshot per kriteria dinamis pada saw_calculation_criterion_values agar histori FINAL tetap konsisten

ALTER TABLE servqual_criteria
    MODIFY COLUMN code VARCHAR(16) NOT NULL,
    MODIFY COLUMN attribute_type ENUM('BENEFIT', 'COST') NOT NULL DEFAULT 'BENEFIT',
    ADD COLUMN default_weight INT NOT NULL DEFAULT 20 AFTER attribute_type,
    ADD COLUMN is_active TINYINT(1) NOT NULL DEFAULT 1 AFTER default_weight,
    ADD COLUMN sort_order INT NOT NULL DEFAULT 1 AFTER is_active,
    ADD CONSTRAINT chk_servqual_default_weight CHECK (default_weight BETWEEN 1 AND 100);

ALTER TABLE saw_calculation_details
    MODIFY COLUMN weakest_criteria_code VARCHAR(16) NOT NULL;

UPDATE servqual_criteria SET default_weight = 80, sort_order = 1 WHERE code = 'C1';
UPDATE servqual_criteria SET default_weight = 95, sort_order = 2 WHERE code = 'C2';
UPDATE servqual_criteria SET default_weight = 85, sort_order = 3 WHERE code = 'C3';
UPDATE servqual_criteria SET default_weight = 75, sort_order = 4 WHERE code = 'C4';
UPDATE servqual_criteria SET default_weight = 65, sort_order = 5 WHERE code = 'C5';

CREATE TABLE saw_calculation_criterion_values (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    detail_id BIGINT NOT NULL,
    criteria_id BIGINT NOT NULL,
    criteria_code VARCHAR(16) NOT NULL,
    criteria_name VARCHAR(100) NOT NULL,
    attribute_type ENUM('BENEFIT', 'COST') NOT NULL,
    raw_weight INT NOT NULL,
    normalized_weight DECIMAL(10, 6) NOT NULL,
    avg_score DECIMAL(10, 6) NOT NULL,
    norm_score DECIMAL(10, 6) NOT NULL,
    UNIQUE KEY uq_crit_val_detail_criteria (detail_id, criteria_id),
    CONSTRAINT fk_crit_val_detail FOREIGN KEY (detail_id) REFERENCES saw_calculation_details (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_crit_val_criteria FOREIGN KEY (criteria_id) REFERENCES servqual_criteria (id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
