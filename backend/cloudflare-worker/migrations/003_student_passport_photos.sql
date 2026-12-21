-- Biruk Taekwondo Academy — Student Passport Photo & Telegram Bot Photo Submission Migration (v1.5+)

ALTER TABLE students ADD COLUMN photo_url TEXT NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN photo_mime_type TEXT NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN photo_source TEXT NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN photo_updated_at TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS student_photos (
    student_id TEXT PRIMARY KEY,
    mime_type TEXT NOT NULL,
    photo_base64 TEXT NOT NULL,
    file_name TEXT NOT NULL DEFAULT 'passport.jpg',
    size_bytes INTEGER NOT NULL DEFAULT 0,
    source TEXT NOT NULL DEFAULT 'admin', -- 'admin' | 'telegram'
    uploaded_by TEXT NOT NULL DEFAULT '',
    telegram_file_id TEXT NOT NULL DEFAULT '',
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS telegram_pair_codes (
    code TEXT PRIMARY KEY,
    student_id TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    used_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_student_photos_updated_at
ON student_photos(updated_at DESC);
