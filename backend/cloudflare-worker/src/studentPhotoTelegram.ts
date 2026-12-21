/**
 * Biruk Taekwondo Academy — Student Passport Photo & Telegram Bot Photo Routes
 *
 * Supports:
 *  - Admin upload / replace / delete student passport photo:
 *      POST/PUT /students/:studentId/photo  &  /admin/students/:studentId/photo
 *      DELETE   /students/:studentId/photo  &  /admin/students/:studentId/photo
 *  - Authenticated photo retrieval:
 *      GET /students/:studentId/photo
 *      GET /student/me/photo
 *  - Telegram Bot webhook for student passport photo submission:
 *      POST /telegram/webhook
 *
 * Security:
 *  - TELEGRAM_BOT_TOKEN and TELEGRAM_WEBHOOK_SECRET remain strictly server-side in Worker `env`.
 *  - Webhook verifies X-Telegram-Bot-Api-Secret-Token via constant-time comparison.
 *  - Telegram photo uploads accept only chats verified against a linked student record
 *    (or redeemed against a valid unexpired telegram_pair_codes entry).
 *  - Upload routes validate JPEG/PNG/WEBP magic bytes and enforce a 5 MB max size.
 */

import type { FirestoreQueryExecutor } from './paymentRecipientFirestore.ts';

const STUDENT_ID_PATTERN = /^[A-Za-z0-9_-]{3,24}$/;

function isValidStudentId(studentId: string): boolean {
  return STUDENT_ID_PATTERN.test(studentId.trim());
}

async function findFirestoreStudent(
  firestore: FirestoreQueryExecutor,
  rawStudentId: string
): Promise<{ docId: string; data: Record<string, unknown> } | null> {
  const cleanId = rawStudentId.trim();
  if (!isValidStudentId(cleanId)) return null;

  const direct = await firestore.getDocument('students', cleanId);
  if (direct) return { docId: cleanId, data: direct };

  for (const field of ['studentId', 'student_id']) {
    const matches = await firestore.queryCollection(
      'students',
      [{ field, op: 'EQUAL', value: cleanId }],
      1
    );
    if (matches.length > 0) return { docId: matches[0].id, data: matches[0].data };
    const upper = cleanId.toUpperCase();
    if (upper !== cleanId) {
      const upperMatches = await firestore.queryCollection(
        'students',
        [{ field, op: 'EQUAL', value: upper }],
        1
      );
      if (upperMatches.length > 0) return { docId: upperMatches[0].id, data: upperMatches[0].data };
    }
  }
  return null;
}

export interface PhotoTelegramEnv {
  DB?: D1Database;
  TELEGRAM_BOT_TOKEN?: string;
  TELEGRAM_WEBHOOK_SECRET?: string;
}

export interface PhotoAuthContext {
  userId: string;
  role: string;
  studentId?: string;
  displayName?: string;
  email?: string;
}

export const MAX_PASSPORT_PHOTO_BYTES = 5 * 1024 * 1024; // 5 MB
const ALLOWED_MIME_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);
const ADMIN_ROLES = new Set(['ADMIN', 'SUPER_ADMIN', 'ACADEMY_ADMIN']);
const STAFF_VIEW_ROLES = new Set([
  'ADMIN',
  'SUPER_ADMIN',
  'ACADEMY_ADMIN',
  'MASTER',
  'REGISTRATION_OFFICER',
  'COACH',
  'ACCOUNTANT',
]);

const json = (payload: unknown, status = 200) =>
  new Response(JSON.stringify(payload), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });

const isAdminRole = (role: string) => ADMIN_ROLES.has(role.trim().toUpperCase());
const canViewStudentPhotoRole = (role: string) => STAFF_VIEW_ROLES.has(role.trim().toUpperCase());

function timingSafeEqual(a: string, b: string): boolean {
  const enc = new TextEncoder();
  const ab = enc.encode(a);
  const bb = enc.encode(b);
  if (ab.length !== bb.length) return false;
  let diff = 0;
  for (let i = 0; i < ab.length; i++) {
    diff |= ab[i] ^ bb[i];
  }
  return diff === 0;
}

export function detectImageMimeFromBytes(bytes: Uint8Array): string | null {
  if (bytes.length < 12) return null;
  // JPEG: FF D8 FF
  if (bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return 'image/jpeg';
  }
  // PNG: 89 50 4E 47 0D 0A 1A 0A
  if (
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  ) {
    return 'image/png';
  }
  // WEBP: RIFF....WEBP
  if (
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    return 'image/webp';
  }
  return null;
}

function bytesToBase64(bytes: Uint8Array): string {
  let bin = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const sub = bytes.subarray(i, Math.min(i + chunkSize, bytes.length));
    bin += String.fromCharCode(...sub);
  }
  return btoa(bin);
}

function base64ToBytes(raw: string): Uint8Array {
  const clean = raw.replace(/^data:image\/[a-zA-Z0-9.+-]+;base64,/, '').replace(/\s+/g, '');
  const bin = atob(clean);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) {
    out[i] = bin.charCodeAt(i);
  }
  return out;
}

function sanitizeFileName(name: string, fallbackExt = 'jpg'): string {
  const cleaned = name.replace(/[^A-Za-z0-9._-]/g, '_').slice(0, 64);
  return cleaned || `passport.${fallbackExt}`;
}

function normalizeMime(rawMime: string | null | undefined, detected: string | null): string | null {
  if (detected && ALLOWED_MIME_TYPES.has(detected)) return detected;
  const lower = (rawMime || '').split(';')[0].trim().toLowerCase();
  if (lower === 'image/jpg') return 'image/jpeg';
  return ALLOWED_MIME_TYPES.has(lower) ? lower : null;
}

async function parseUploadedPhotoPayload(
  request: Request
): Promise<
  | { ok: true; bytes: Uint8Array; mimeType: string; fileName: string }
  | { ok: false; status: number; error: string }
> {
  const contentType = (request.headers.get('content-type') || '').toLowerCase();

  if (contentType.includes('multipart/form-data')) {
    const form = await request.formData().catch(() => null);
    if (!form) return { ok: false, status: 400, error: 'Invalid multipart upload.' };
    const candidate = form.get('file') ?? form.get('photo') ?? form.get('image');
    if (!candidate || typeof candidate === 'string') {
      return { ok: false, status: 400, error: 'Image file field is required.' };
    }
    const file = candidate as File;
    if (file.size <= 0) return { ok: false, status: 400, error: 'Uploaded image is empty.' };
    if (file.size > MAX_PASSPORT_PHOTO_BYTES) {
      return { ok: false, status: 413, error: 'Passport photo must be 5 MB or smaller.' };
    }
    const buf = new Uint8Array(await file.arrayBuffer());
    const detected = detectImageMimeFromBytes(buf);
    if (!detected) {
      return { ok: false, status: 415, error: 'Only valid JPG, PNG, or WEBP passport images are supported.' };
    }
    const mimeType = normalizeMime(file.type, detected) ?? detected;
    const ext = mimeType === 'image/png' ? 'png' : mimeType === 'image/webp' ? 'webp' : 'jpg';
    return {
      ok: true,
      bytes: buf,
      mimeType,
      fileName: sanitizeFileName(file.name || `passport.${ext}`, ext),
    };
  }

  const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
  if (!body) {
    return { ok: false, status: 400, error: 'Expected multipart/form-data or JSON image payload.' };
  }
  const b64 = String(
    body.photoBase64 || body.imageBase64 || body.fileBase64 || body.dataUrl || ''
  ).trim();
  if (!b64) {
    return { ok: false, status: 400, error: 'photoBase64 image data is required.' };
  }
  let bytes: Uint8Array;
  try {
    bytes = base64ToBytes(b64);
  } catch {
    return { ok: false, status: 400, error: 'Invalid base64 image encoding.' };
  }
  if (bytes.length === 0) {
    return { ok: false, status: 400, error: 'Uploaded image is empty.' };
  }
  if (bytes.length > MAX_PASSPORT_PHOTO_BYTES) {
    return { ok: false, status: 413, error: 'Passport photo must be 5 MB or smaller.' };
  }
  const detected = detectImageMimeFromBytes(bytes);
  if (!detected) {
    return { ok: false, status: 415, error: 'Only valid JPG, PNG, or WEBP passport images are supported.' };
  }
  const ext = detected === 'image/png' ? 'png' : detected === 'image/webp' ? 'webp' : 'jpg';
  return {
    ok: true,
    bytes,
    mimeType: detected,
    fileName: sanitizeFileName(String(body.fileName || `passport.${ext}`), ext),
  };
}

interface StoredPhotoRecord {
  studentId: string;
  mimeType: string;
  base64Data: string;
  fileName: string;
  source: 'admin' | 'telegram';
  updatedAt: string;
}

async function saveStudentPhotoD1(
  db: D1Database,
  origin: string,
  studentId: string,
  mimeType: string,
  bytes: Uint8Array,
  fileName: string,
  source: 'admin' | 'telegram',
  actor: string,
  telegramFileId = ''
): Promise<{ photoUrl: string; updatedAt: string }> {
  const nowIso = new Date().toISOString();
  const version = Date.now();
  const photoUrl = `${origin}/students/${encodeURIComponent(studentId)}/photo?v=${version}`;
  const base64 = bytesToBase64(bytes);

  await db
    .prepare(
      `INSERT INTO student_photos (
         student_id, mime_type, photo_base64, file_name, size_bytes, source, uploaded_by, telegram_file_id, updated_at
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT(student_id) DO UPDATE SET
         mime_type = excluded.mime_type,
         photo_base64 = excluded.photo_base64,
         file_name = excluded.file_name,
         size_bytes = excluded.size_bytes,
         source = excluded.source,
         uploaded_by = excluded.uploaded_by,
         telegram_file_id = excluded.telegram_file_id,
         updated_at = excluded.updated_at`
    )
    .bind(studentId, mimeType, base64, fileName, bytes.length, source, actor, telegramFileId, nowIso)
    .run();

  await db
    .prepare(
      `UPDATE students
       SET photo_url = ?, photo_mime_type = ?, photo_source = ?, photo_updated_at = ?, updated_at = ?
       WHERE LOWER(student_id) = LOWER(?)`
    )
    .bind(photoUrl, mimeType, source, nowIso, nowIso, studentId)
    .run();

  return { photoUrl, updatedAt: nowIso };
}

async function saveStudentPhotoFirestore(
  firestore: FirestoreQueryExecutor,
  origin: string,
  docId: string,
  studentId: string,
  mimeType: string,
  bytes: Uint8Array,
  fileName: string,
  source: 'admin' | 'telegram',
  actor: string,
  telegramFileId = ''
): Promise<{ photoUrl: string; updatedAt: string }> {
  // Firestore document cap is 1 MiB (~700 KB binary before base64 overhead)
  if (bytes.length > 700 * 1024) {
    throw new Error('IMAGE_TOO_LARGE_FOR_FIRESTORE');
  }
  const nowIso = new Date().toISOString();
  const version = Date.now();
  const photoUrl = `${origin}/students/${encodeURIComponent(studentId)}/photo?v=${version}`;
  const base64 = bytesToBase64(bytes);

  await firestore.createDocument('studentPhotos', studentId, {
    studentId,
    mimeType,
    photoBase64: base64,
    fileName,
    sizeBytes: bytes.length,
    source,
    uploadedBy: actor,
    telegramFileId,
    updatedAt: nowIso,
  });

  if (firestore.updateDocument) {
    await firestore.updateDocument('students', docId, {
      photoUrl,
      profilePhotoUrl: photoUrl,
      photoMimeType: mimeType,
      photoSource: source,
      photoUpdatedAt: nowIso,
      updatedAt: nowIso,
    });
  }

  return { photoUrl, updatedAt: nowIso };
}

async function sendTelegramMessage(
  botToken: string | undefined,
  chatId: string,
  text: string,
  fetchFn: typeof fetch = fetch
): Promise<void> {
  if (!botToken) return;
  await fetchFn(`https://api.telegram.org/bot${botToken}/sendMessage`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ chat_id: chatId, text }),
  }).catch(() => null);
}

export async function handleStudentPhotoAndTelegramRoutes(
  request: Request,
  env: PhotoTelegramEnv,
  auth: PhotoAuthContext | null,
  url: URL,
  options?: {
    firestore?: FirestoreQueryExecutor | null;
    fetchFn?: typeof fetch;
  }
): Promise<Response | null> {
  const path = url.pathname;
  const method = request.method.toUpperCase();
  const fetchFn = options?.fetchFn ?? fetch;
  const firestore = options?.firestore ?? null;

  // ---------------------------------------------------------------------------
  // 1. PUBLIC WEBHOOK (Secret-Token Verified): POST /telegram/webhook
  // ---------------------------------------------------------------------------
  if (method === 'POST' && path === '/telegram/webhook') {
    const expectedSecret = (env.TELEGRAM_WEBHOOK_SECRET || '').trim();
    if (!expectedSecret) {
      return json({ success: false, error: 'Telegram webhook secret is not configured.' }, 503);
    }
    const providedSecret = (request.headers.get('X-Telegram-Bot-Api-Secret-Token') || '').trim();
    if (!providedSecret || !timingSafeEqual(providedSecret, expectedSecret)) {
      return json({ success: false, error: 'Invalid Telegram webhook secret.' }, 401);
    }

    const update = (await request.json().catch(() => null)) as Record<string, unknown> | null;
    const message = (update?.message ?? update?.edited_message) as Record<string, unknown> | undefined;
    if (!message) {
      return json({ ok: true, ignored: true });
    }

    const chat = message.chat as Record<string, unknown> | undefined;
    const from = message.from as Record<string, unknown> | undefined;
    const chatId = chat?.id !== undefined ? String(chat.id) : '';
    const username = String(from?.username || '').trim();
    if (!chatId) {
      return json({ ok: true, ignored: true });
    }

    const text = String(message.text || message.caption || '').trim();

    // Locate linked student by telegram_chat_id
    let linkedStudent: { docId: string; studentId: string; fullName: string } | null = null;
    if (env.DB) {
      const row = await env.DB.prepare(
        `SELECT student_id, full_name FROM students WHERE telegram_chat_id = ? LIMIT 1`
      )
        .bind(chatId)
        .first<{ student_id: string; full_name: string }>();
      if (row) {
        linkedStudent = { docId: row.student_id, studentId: row.student_id, fullName: row.full_name };
      }
    } else if (firestore) {
      const matches = await firestore.queryCollection(
        'students',
        [{ field: 'telegramChatId', op: 'EQUAL', value: chatId }],
        1
      );
      if (matches.length > 0) {
        const d = matches[0].data;
        linkedStudent = {
          docId: matches[0].id,
          studentId: String(d.studentId || matches[0].id),
          fullName: String(d.fullName || 'Student'),
        };
      }
    }

    // Handle one-time pairing command: /pair <CODE> or /start <CODE>
    const pairMatch = text.match(/^\/(?:pair|start)\s+([A-Za-z0-9_-]{4,32})$/i);
    if (pairMatch && !linkedStudent && env.DB) {
      const code = pairMatch[1].trim();
      const nowIso = new Date().toISOString();
      const pairRow = await env.DB.prepare(
        `SELECT code, student_id, expires_at, used_at FROM telegram_pair_codes WHERE code = ? LIMIT 1`
      )
        .bind(code)
        .first<{ code: string; student_id: string; expires_at: string; used_at: string | null }>();

      if (!pairRow || pairRow.used_at || pairRow.expires_at < nowIso) {
        await sendTelegramMessage(
          env.TELEGRAM_BOT_TOKEN,
          chatId,
          'Pairing code is invalid or expired. Ask academy administration for a fresh code.',
          fetchFn
        );
        return json({ ok: true, linked: false });
      }

      await env.DB.prepare(
        `UPDATE telegram_pair_codes SET used_at = ? WHERE code = ?`
      )
        .bind(nowIso, code)
        .run();
      await env.DB.prepare(
        `UPDATE students SET telegram_chat_id = ?, telegram_username = ?, updated_at = ? WHERE LOWER(student_id) = LOWER(?)`
      )
        .bind(chatId, username, nowIso, pairRow.student_id)
        .run();

      const stu = await env.DB.prepare(
        `SELECT student_id, full_name FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
      )
        .bind(pairRow.student_id)
        .first<{ student_id: string; full_name: string }>();

      if (stu) {
        linkedStudent = { docId: stu.student_id, studentId: stu.student_id, fullName: stu.full_name };
      }

      await sendTelegramMessage(
        env.TELEGRAM_BOT_TOKEN,
        chatId,
        `Linked to ${linkedStudent?.fullName || pairRow.student_id} (ID ${pairRow.student_id}). Send a clear passport-size photo now to update your profile picture.`,
        fetchFn
      );
      if (!message.photo && !message.document) {
        return json({ ok: true, linked: true, studentId: pairRow.student_id });
      }
    }

    // Check if photo or image document is attached
    const photoSizes = Array.isArray(message.photo)
      ? (message.photo as Array<Record<string, unknown>>)
      : [];
    const docObj = message.document as Record<string, unknown> | undefined;
    const docMime = String(docObj?.mime_type || '').toLowerCase();
    const hasImageDoc = !!docObj?.file_id && ALLOWED_MIME_TYPES.has(docMime);

    if (photoSizes.length === 0 && !hasImageDoc) {
      if (text.startsWith('/start') || text.startsWith('/help') || text.startsWith('/photo')) {
        const reply = linkedStudent
          ? `Hi ${linkedStudent.fullName} (ID ${linkedStudent.studentId}). Send a clear passport-size photo directly in this chat to update your Biruk Taekwondo profile picture.`
          : 'Your Telegram account is not linked yet. Ask academy administration to link your Telegram or send /pair <CODE>, then send your passport-size photo.';
        await sendTelegramMessage(env.TELEGRAM_BOT_TOKEN, chatId, reply, fetchFn);
      }
      return json({ ok: true, handled: true });
    }

    if (!linkedStudent) {
      await sendTelegramMessage(
        env.TELEGRAM_BOT_TOKEN,
        chatId,
        'Your Telegram chat is not linked to a student account yet. Ask academy administration to link your account before sending your passport photo.',
        fetchFn
      );
      return json({ ok: true, rejected: 'unlinked_chat' });
    }

    if (!env.TELEGRAM_BOT_TOKEN) {
      return json({ success: false, error: 'TELEGRAM_BOT_TOKEN is not configured.' }, 503);
    }

    // Pick largest photo under 5 MB or image document
    let selectedFileId = '';
    if (photoSizes.length > 0) {
      const sorted = [...photoSizes].sort(
        (a, b) => Number(b.file_size || 0) - Number(a.file_size || 0)
      );
      const underLimit = sorted.find((p) => Number(p.file_size || 0) <= MAX_PASSPORT_PHOTO_BYTES);
      selectedFileId = String((underLimit || sorted[sorted.length - 1])?.file_id || '');
    } else if (hasImageDoc) {
      if (Number(docObj?.file_size || 0) > MAX_PASSPORT_PHOTO_BYTES) {
        await sendTelegramMessage(
          env.TELEGRAM_BOT_TOKEN,
          chatId,
          'Image is too large. Please send a passport photo under 5 MB.',
          fetchFn
        );
        return json({ ok: true, rejected: 'file_too_large' });
      }
      selectedFileId = String(docObj?.file_id || '');
    }

    if (!selectedFileId) {
      return json({ ok: true, ignored: true });
    }

    const getFileRes = await fetchFn(
      `https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/getFile?file_id=${encodeURIComponent(selectedFileId)}`
    );
    if (!getFileRes.ok) {
      return json({ success: false, error: 'Failed to resolve Telegram file path.' }, 502);
    }
    const getFileJson = (await getFileRes.json()) as {
      ok?: boolean;
      result?: { file_path?: string; file_size?: number };
    };
    const filePath = getFileJson.result?.file_path;
    if (!getFileJson.ok || !filePath || filePath.includes('..')) {
      return json({ success: false, error: 'Invalid Telegram file metadata.' }, 502);
    }

    const fileRes = await fetchFn(
      `https://api.telegram.org/file/bot${env.TELEGRAM_BOT_TOKEN}/${filePath}`
    );
    if (!fileRes.ok) {
      return json({ success: false, error: 'Failed to download Telegram photo.' }, 502);
    }
    const bytes = new Uint8Array(await fileRes.arrayBuffer());
    if (bytes.length === 0 || bytes.length > MAX_PASSPORT_PHOTO_BYTES) {
      await sendTelegramMessage(
        env.TELEGRAM_BOT_TOKEN,
        chatId,
        'Passport photo must be non-empty and 5 MB or smaller.',
        fetchFn
      );
      return json({ ok: true, rejected: 'invalid_size' });
    }

    const detectedMime = detectImageMimeFromBytes(bytes);
    if (!detectedMime) {
      await sendTelegramMessage(
        env.TELEGRAM_BOT_TOKEN,
        chatId,
        'Unsupported file type. Please send a JPG, PNG, or WEBP passport photo.',
        fetchFn
      );
      return json({ ok: true, rejected: 'invalid_image' });
    }

    const ext = detectedMime === 'image/png' ? 'png' : detectedMime === 'image/webp' ? 'webp' : 'jpg';
    const fileName = `telegram_${linkedStudent.studentId}.${ext}`;
    const origin = url.origin;

    let saved: { photoUrl: string; updatedAt: string };
    if (env.DB) {
      saved = await saveStudentPhotoD1(
        env.DB,
        origin,
        linkedStudent.studentId,
        detectedMime,
        bytes,
        fileName,
        'telegram',
        `telegram:${chatId}`,
        selectedFileId
      );
      await env.DB.prepare(
        `INSERT INTO notifications (
           id, recipient_student_id, category, title, message, action_route, created_by, created_at
         ) VALUES (?, ?, 'general', 'Passport Photo Updated', ?, 'profile', 'telegram-bot', ?)`
      )
        .bind(
          crypto.randomUUID(),
          linkedStudent.studentId,
          'Your passport-size photo sent via Telegram is now on your profile.',
          saved.updatedAt
        )
        .run()
        .catch(() => null);
    } else if (firestore) {
      saved = await saveStudentPhotoFirestore(
        firestore,
        origin,
        linkedStudent.docId,
        linkedStudent.studentId,
        detectedMime,
        bytes,
        fileName,
        'telegram',
        `telegram:${chatId}`,
        selectedFileId
      );
    } else {
      return json({ success: false, error: 'Storage backend not configured.' }, 503);
    }

    await sendTelegramMessage(
      env.TELEGRAM_BOT_TOKEN,
      chatId,
      `Passport photo updated for ${linkedStudent.fullName} (ID ${linkedStudent.studentId}). Refresh your Profile page in the app to view it.`,
      fetchFn
    );

    return json({
      ok: true,
      success: true,
      studentId: linkedStudent.studentId,
      photoUrl: saved.photoUrl,
      source: 'telegram',
      updatedAt: saved.updatedAt,
    });
  }

  // ---------------------------------------------------------------------------
  // Match photo routes:
  //   /student/me/photo
  //   /students/:studentId/photo
  //   /admin/students/:studentId/photo
  // ---------------------------------------------------------------------------
  let targetStudentId: string | null = null;
  let isAdminRoute = false;

  if (path === '/student/me/photo') {
    if (!auth) return json({ success: false, error: 'Authentication required' }, 401);
    if (!auth.studentId) return json({ success: false, error: 'Student account required' }, 403);
    targetStudentId = auth.studentId;
  } else {
    const adminMatch = path.match(/^\/admin\/students\/([^/]+)\/photo$/);
    const stdMatch = path.match(/^\/students\/([^/]+)\/photo$/);
    const rawId = adminMatch?.[1] ?? stdMatch?.[1] ?? null;
    if (!rawId) return null;
    isAdminRoute = !!adminMatch;
    targetStudentId = decodeURIComponent(rawId).trim();
  }

  if (!auth) {
    return json({ success: false, error: 'Authentication required' }, 401);
  }

  if (!targetStudentId || !isValidStudentId(targetStudentId)) {
    return json({ success: false, error: 'Invalid Student ID.' }, 400);
  }

  // GET /students/:studentId/photo or GET /student/me/photo
  if (method === 'GET') {
    const isSelf =
      auth.role.toUpperCase() === 'STUDENT' &&
      auth.studentId?.trim().toLowerCase() === targetStudentId.toLowerCase();
    if (!isSelf && !canViewStudentPhotoRole(auth.role)) {
      return json({ success: false, error: 'Access denied.' }, 403);
    }

    let record: StoredPhotoRecord | null = null;
    if (env.DB) {
      const row = await env.DB.prepare(
        `SELECT student_id, mime_type, photo_base64, file_name, source, updated_at
         FROM student_photos WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
      )
        .bind(targetStudentId)
        .first<{
          student_id: string;
          mime_type: string;
          photo_base64: string;
          file_name: string;
          source: 'admin' | 'telegram';
          updated_at: string;
        }>();
      if (row) {
        record = {
          studentId: row.student_id,
          mimeType: row.mime_type,
          base64Data: row.photo_base64,
          fileName: row.file_name,
          source: row.source,
          updatedAt: row.updated_at,
        };
      }
    } else if (firestore) {
      const doc = await firestore.getDocument('studentPhotos', targetStudentId);
      if (doc && typeof doc.photoBase64 === 'string') {
        record = {
          studentId: String(doc.studentId || targetStudentId),
          mimeType: String(doc.mimeType || 'image/jpeg'),
          base64Data: doc.photoBase64,
          fileName: String(doc.fileName || 'passport.jpg'),
          source: doc.source === 'telegram' ? 'telegram' : 'admin',
          updatedAt: String(doc.updatedAt || ''),
        };
      }
    }

    if (!record) {
      return json({ success: false, error: 'Passport photo not found.' }, 404);
    }

    const bytes = base64ToBytes(record.base64Data);
    return new Response(bytes, {
      status: 200,
      headers: {
        'Content-Type': record.mimeType || 'image/jpeg',
        'X-Content-Type-Options': 'nosniff',
        'Cache-Control': 'private, max-age=300',
      },
    });
  }

  // POST or PUT /students/:studentId/photo or /admin/students/:studentId/photo
  if (method === 'POST' || method === 'PUT') {
    if (!isAdminRole(auth.role)) {
      return json({ success: false, error: 'Only administrators can set student passport photos.' }, 403);
    }
    const parsed = await parseUploadedPhotoPayload(request);
    if (!parsed.ok) {
      return json({ success: false, error: parsed.error }, parsed.status);
    }

    const actor = auth.email || auth.userId;
    if (env.DB) {
      const student = await env.DB.prepare(
        `SELECT student_id, full_name FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
      )
        .bind(targetStudentId)
        .first<{ student_id: string; full_name: string }>();
      if (!student) {
        return json({ success: false, error: `Student ${targetStudentId} not found.` }, 404);
      }
      const saved = await saveStudentPhotoD1(
        env.DB,
        url.origin,
        student.student_id,
        parsed.mimeType,
        parsed.bytes,
        parsed.fileName,
        'admin',
        actor
      );
      return json({
        success: true,
        studentId: student.student_id,
        photoUrl: saved.photoUrl,
        profilePhotoUrl: saved.photoUrl,
        mimeType: parsed.mimeType,
        source: 'admin',
        updatedAt: saved.updatedAt,
      });
    }

    if (firestore) {
      const student = await findFirestoreStudent(firestore, targetStudentId);
      if (!student) {
        return json({ success: false, error: `Student ${targetStudentId} not found.` }, 404);
      }
      const resolvedId = String(student.data.studentId || student.docId);
      try {
        const saved = await saveStudentPhotoFirestore(
          firestore,
          url.origin,
          student.docId,
          resolvedId,
          parsed.mimeType,
          parsed.bytes,
          parsed.fileName,
          'admin',
          actor
        );
        return json({
          success: true,
          studentId: resolvedId,
          photoUrl: saved.photoUrl,
          profilePhotoUrl: saved.photoUrl,
          mimeType: parsed.mimeType,
          source: 'admin',
          updatedAt: saved.updatedAt,
        });
      } catch (err) {
        if (err instanceof Error && err.message === 'IMAGE_TOO_LARGE_FOR_FIRESTORE') {
          return json(
            { success: false, error: 'Passport photo exceeds 700 KB inline storage limit.' },
            413
          );
        }
        throw err;
      }
    }

    return json({ success: false, error: 'Storage backend not configured.' }, 503);
  }

  // DELETE /students/:studentId/photo or /admin/students/:studentId/photo
  if (method === 'DELETE') {
    if (!isAdminRole(auth.role)) {
      return json({ success: false, error: 'Only administrators can remove student passport photos.' }, 403);
    }
    const nowIso = new Date().toISOString();
    if (env.DB) {
      const student = await env.DB.prepare(
        `SELECT student_id FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
      )
        .bind(targetStudentId)
        .first<{ student_id: string }>();
      if (!student) {
        return json({ success: false, error: `Student ${targetStudentId} not found.` }, 404);
      }
      await env.DB.prepare(`DELETE FROM student_photos WHERE LOWER(student_id) = LOWER(?)`)
        .bind(student.student_id)
        .run();
      await env.DB.prepare(
        `UPDATE students SET photo_url = '', photo_mime_type = '', photo_source = '', photo_updated_at = ?, updated_at = ?
         WHERE LOWER(student_id) = LOWER(?)`
      )
        .bind(nowIso, nowIso, student.student_id)
        .run();
      return json({ success: true, studentId: student.student_id, photoUrl: '', updatedAt: nowIso });
    }

    if (firestore) {
      const student = await findFirestoreStudent(firestore, targetStudentId);
      if (!student) {
        return json({ success: false, error: `Student ${targetStudentId} not found.` }, 404);
      }
      const resolvedId = String(student.data.studentId || student.docId);
      if (firestore.updateDocument) {
        await firestore.updateDocument('students', student.docId, {
          photoUrl: '',
          profilePhotoUrl: '',
          photoMimeType: '',
          photoSource: '',
          photoUpdatedAt: nowIso,
          updatedAt: nowIso,
        });
      }
      return json({ success: true, studentId: resolvedId, photoUrl: '', updatedAt: nowIso });
    }

    return json({ success: false, error: 'Storage backend not configured.' }, 503);
  }

  return isAdminRoute ? json({ success: false, error: 'Method not allowed.' }, 405) : null;
}
