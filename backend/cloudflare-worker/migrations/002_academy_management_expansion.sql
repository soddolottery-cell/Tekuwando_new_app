-- Biruk Taekwondo Academy — Academy Management System Expansion D1 Migration (v1.4+)
-- Adds Attendance, Staff Directory, Training Schedule, Audit Logs, Password Recovery,
-- Optional Weight (kg), and Permanent Non-Reusable 6-Digit Student ID Sequence.

-- 1. Optional weight class on students (in kg) and permanent 6-digit student ID counter
ALTER TABLE students ADD COLUMN weight_kg REAL;

CREATE TABLE IF NOT EXISTS academy_counters (
    counter_key TEXT PRIMARY KEY,
    next_value INTEGER NOT NULL
);

INSERT OR IGNORE INTO academy_counters (counter_key, next_value)
VALUES ('student_id_6digit', 100001);

-- 2. Attendance Management
CREATE TABLE IF NOT EXISTS attendance_records (
    id TEXT PRIMARY KEY,
    student_id TEXT NOT NULL,
    student_name TEXT NOT NULL DEFAULT '',
    belt TEXT NOT NULL DEFAULT '',
    session_date TEXT NOT NULL,
    ethiopian_date TEXT NOT NULL DEFAULT '',
    session_name TEXT NOT NULL DEFAULT 'General Training',
    status TEXT NOT NULL DEFAULT 'PRESENT', -- 'PRESENT', 'ABSENT', 'LATE', 'EXCUSED'
    notes TEXT NOT NULL DEFAULT '',
    recorded_by TEXT NOT NULL,
    recorded_at TEXT NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_attendance_unique_session
ON attendance_records(student_id, session_date, session_name);

-- 3. Staff & Coach Directory
CREATE TABLE IF NOT EXISTS staff_members (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    phone TEXT NOT NULL DEFAULT '',
    role TEXT NOT NULL DEFAULT 'COACH', -- 'SUPER_ADMIN', 'ACADEMY_ADMIN', 'MASTER', 'COACH', 'ACCOUNTANT', 'REGISTRATION_OFFICER'
    specialization TEXT NOT NULL DEFAULT '',
    is_active INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

-- 4. Training Timetable
CREATE TABLE IF NOT EXISTS training_schedule (
    id TEXT PRIMARY KEY,
    day_of_week TEXT NOT NULL,
    time_range TEXT NOT NULL,
    group_name TEXT NOT NULL,
    coach TEXT NOT NULL DEFAULT '',
    location TEXT NOT NULL DEFAULT 'Main Dojang',
    created_by TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

-- 5. Academy Admin Audit Trail
CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id TEXT PRIMARY KEY,
    actor_email TEXT NOT NULL,
    actor_role TEXT NOT NULL,
    action TEXT NOT NULL,
    target_type TEXT NOT NULL DEFAULT '',
    target_id TEXT NOT NULL DEFAULT '',
    details TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL
);

-- 6. Password Recovery Requests (admin-verified reset queue)
CREATE TABLE IF NOT EXISTS password_recovery_requests (
    id TEXT PRIMARY KEY,
    identifier TEXT NOT NULL,
    contact_phone TEXT NOT NULL DEFAULT '',
    reason TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'PENDING',
    created_at TEXT NOT NULL
);
