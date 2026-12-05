-- V4__remove_quality_category.sql
-- Menghapus kolom quality_category dari saw_calculation_details agar seluruh lapisan selaras tanpa pemetaan kategori mutu.

ALTER TABLE saw_calculation_details
    DROP COLUMN quality_category;
