CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('ADMIN', 'MANAJER')),
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

CREATE TABLE IF NOT EXISTS criteria (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    type TEXT NOT NULL CHECK (type IN ('BENEFIT', 'COST')),
    raw_weight REAL NOT NULL CHECK (raw_weight > 0),
    normalized_weight REAL NOT NULL CHECK (normalized_weight > 0 AND normalized_weight <= 1.0),
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
);

CREATE TABLE IF NOT EXISTS service_alternatives (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
);

CREATE TABLE IF NOT EXISTS evaluation_periods (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    period_code TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    is_active INTEGER NOT NULL DEFAULT 0 CHECK (is_active IN (0, 1)),
    calculated_at TEXT
);

CREATE TABLE IF NOT EXISTS evaluation_scores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    period_id INTEGER NOT NULL,
    alternative_id INTEGER NOT NULL,
    criterion_id INTEGER NOT NULL,
    score_value REAL NOT NULL CHECK (score_value >= 1.0 AND score_value <= 5.0),
    respondent_count INTEGER NOT NULL DEFAULT 0 CHECK (respondent_count >= 0),
    UNIQUE (period_id, alternative_id, criterion_id),
    FOREIGN KEY (period_id) REFERENCES evaluation_periods(id) ON DELETE RESTRICT,
    FOREIGN KEY (alternative_id) REFERENCES service_alternatives(id) ON DELETE RESTRICT,
    FOREIGN KEY (criterion_id) REFERENCES criteria(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS calculation_results (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    period_id INTEGER NOT NULL,
    alternative_id INTEGER NOT NULL,
    preference_score REAL NOT NULL,
    rank_position INTEGER NOT NULL CHECK (rank_position >= 1),
    status_label TEXT NOT NULL,
    weakest_criterion_code TEXT NOT NULL,
    weakest_criterion_score REAL NOT NULL,
    smart_weights_snapshot_json TEXT NOT NULL,
    UNIQUE (period_id, alternative_id),
    FOREIGN KEY (period_id) REFERENCES evaluation_periods(id) ON DELETE RESTRICT,
    FOREIGN KEY (alternative_id) REFERENCES service_alternatives(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_evaluation_scores_period
    ON evaluation_scores (period_id);

CREATE INDEX IF NOT EXISTS idx_calculation_results_period_rank
    ON calculation_results (period_id, rank_position);
