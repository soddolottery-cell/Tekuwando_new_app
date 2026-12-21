-- Biruk Taekwondo Academy — Enterprise Upgrade D1 / SQLite Migration (API v1.3.1+)
-- Apply this migration to the Academy Cloudflare D1 database before deploying upgradeRoutes.ts.

-- 1. Payment submissions: payer vs beneficiary & atomic duplicate-payment protection
ALTER TABLE payment_submissions ADD COLUMN payer_student_id TEXT;
ALTER TABLE payment_submissions ADD COLUMN payer_name TEXT;
ALTER TABLE payment_submissions ADD COLUMN beneficiary_student_id TEXT;
ALTER TABLE payment_submissions ADD COLUMN beneficiary_name TEXT;
ALTER TABLE payment_submissions ADD COLUMN is_third_party INTEGER NOT NULL DEFAULT 0;

-- Backfill existing records so beneficiary_student_id defaults to student_id
UPDATE payment_submissions
SET beneficiary_student_id = COALESCE(beneficiary_student_id, student_id),
    beneficiary_name = COALESCE(beneficiary_name, student_name),
    payer_student_id = COALESCE(payer_student_id, student_id),
    payer_name = COALESCE(payer_name, student_name)
WHERE beneficiary_student_id IS NULL;

-- Atomic server-side duplicate lock: only ONE active ('pending' or 'approved') submission
-- is permitted per beneficiary student per Ethiopian billing period (year + month).
CREATE UNIQUE INDEX IF NOT EXISTS idx_payments_active_period
ON payment_submissions(beneficiary_student_id, ethiopian_year, ethiopian_month)
WHERE status IN ('pending', 'approved');

CREATE INDEX IF NOT EXISTS idx_payments_beneficiary_status
ON payment_submissions(beneficiary_student_id, status, ethiopian_year, ethiopian_month);

CREATE TABLE IF NOT EXISTS payment_audit_logs (
    id TEXT PRIMARY KEY,
    event_type TEXT NOT NULL, -- 'DUPLICATE_ATTEMPT', 'APPROVED', 'REJECTED', 'SUBMITTED'
    payer_student_id TEXT,
    payer_name TEXT,
    beneficiary_student_id TEXT,
    beneficiary_name TEXT,
    ethiopian_month INTEGER,
    ethiopian_year INTEGER,
    billing_period_label TEXT,
    bank_reference TEXT,
    reason TEXT,
    actor_id TEXT,
    created_at TEXT NOT NULL
);

-- 2. Online Examinations & Question Bank
CREATE TABLE IF NOT EXISTS examinations (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Belt Theory',
    target_belt TEXT NOT NULL DEFAULT '',
    eligible_groups TEXT NOT NULL DEFAULT '',
    eligible_student_ids TEXT NOT NULL DEFAULT '',
    instructions TEXT NOT NULL DEFAULT '',
    start_at TEXT NOT NULL DEFAULT '',
    close_at TEXT NOT NULL DEFAULT '',
    duration_minutes INTEGER NOT NULL DEFAULT 30,
    total_marks INTEGER NOT NULL DEFAULT 100,
    passing_marks INTEGER NOT NULL DEFAULT 60,
    is_published INTEGER NOT NULL DEFAULT 0,
    is_closed INTEGER NOT NULL DEFAULT 0,
    is_archived INTEGER NOT NULL DEFAULT 0,
    created_by TEXT NOT NULL,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS exam_questions (
    id TEXT PRIMARY KEY,
    exam_id TEXT NOT NULL,
    order_index INTEGER NOT NULL DEFAULT 0,
    question_text TEXT NOT NULL,
    question_type TEXT NOT NULL, -- 'MCQ', 'TRUE_FALSE', 'SHORT_ANSWER'
    options_json TEXT NOT NULL DEFAULT '[]',
    correct_answer TEXT NOT NULL DEFAULT '',
    marks INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL,
    FOREIGN KEY (exam_id) REFERENCES examinations(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_exam_questions_exam
ON exam_questions(exam_id, order_index);

-- One active/submitted attempt per student per exam
CREATE TABLE IF NOT EXISTS exam_attempts (
    id TEXT PRIMARY KEY,
    exam_id TEXT NOT NULL,
    student_id TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'in_progress', -- 'in_progress', 'submitted', 'graded'
    started_at TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    submitted_at TEXT,
    auto_score INTEGER NOT NULL DEFAULT 0,
    final_score INTEGER,
    total_marks INTEGER NOT NULL DEFAULT 0,
    passing_marks INTEGER NOT NULL DEFAULT 0,
    percentage REAL NOT NULL DEFAULT 0,
    passed INTEGER NOT NULL DEFAULT 0,
    examiner_comments TEXT NOT NULL DEFAULT '',
    published INTEGER NOT NULL DEFAULT 0,
    published_at TEXT,
    published_by TEXT,
    FOREIGN KEY (exam_id) REFERENCES examinations(id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_exam_attempts_unique_student
ON exam_attempts(exam_id, student_id);

CREATE TABLE IF NOT EXISTS exam_answers (
    id TEXT PRIMARY KEY,
    attempt_id TEXT NOT NULL,
    question_id TEXT NOT NULL,
    answer_text TEXT NOT NULL DEFAULT '',
    is_correct INTEGER,
    marks_awarded INTEGER NOT NULL DEFAULT 0,
    updated_at TEXT NOT NULL,
    FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_exam_answers_unique
ON exam_answers(attempt_id, question_id);

-- 3. Categorized Notifications & Read Tracking
CREATE TABLE IF NOT EXISTS notifications (
    id TEXT PRIMARY KEY,
    recipient_student_id TEXT, -- NULL means broadcast to all students
    category TEXT NOT NULL DEFAULT 'general', -- 'general', 'payment', 'exam_notice', 'exam_result', 'training_schedule', 'important'
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    action_route TEXT DEFAULT '',
    created_by TEXT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS notification_reads (
    notification_id TEXT NOT NULL,
    student_id TEXT NOT NULL,
    read_at TEXT NOT NULL,
    PRIMARY KEY (notification_id, student_id),
    FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE CASCADE
);

-- 4. Academy Bank Transfer Settings (singleton row id = 1)
CREATE TABLE IF NOT EXISTS academy_bank_settings (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    bank_name TEXT NOT NULL DEFAULT '',
    bank_account_number TEXT NOT NULL DEFAULT '',
    bank_account_holder TEXT NOT NULL DEFAULT '',
    updated_by TEXT DEFAULT '',
    updated_at TEXT NOT NULL DEFAULT ''
);

INSERT OR IGNORE INTO academy_bank_settings (id, bank_name, bank_account_number, bank_account_holder, updated_by, updated_at)
VALUES (1, '', '', '', '', '');

