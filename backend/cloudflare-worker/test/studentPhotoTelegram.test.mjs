import test from 'node:test';
import assert from 'node:assert/strict';
import {
  detectImageMimeFromBytes,
  handleStudentPhotoAndTelegramRoutes,
} from '../src/studentPhotoTelegram.ts';

// Minimal valid PNG header + IHDR bytes
const SAMPLE_PNG_BYTES = new Uint8Array([
  0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
  0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
]);

// Minimal valid JPEG SOI + APP0 bytes
const SAMPLE_JPEG_BYTES = new Uint8Array([
  0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46,
  0x49, 0x46, 0x00, 0x01,
]);

function makeMockFirestorePhotoEnv() {
  const students = new Map([
    [
      '10001',
      {
        studentId: '10001',
        fullName: 'Ambesa Girma',
        belt: 'White Belt',
        status: 'active',
        telegramChatId: '55119988',
        telegramUsername: 'ambesa_tkd',
        photoUrl: '',
      },
    ],
    [
      '10002',
      {
        studentId: '10002',
        fullName: 'Dawit Bekele',
        belt: 'Yellow Belt',
        status: 'active',
        telegramChatId: '',
        photoUrl: '',
      },
    ],
  ]);
  const studentPhotos = new Map();

  const firestore = {
    async getDocument(collectionPath, docId) {
      if (collectionPath === 'students') return students.get(docId) ?? null;
      if (collectionPath === 'studentPhotos') return studentPhotos.get(docId) ?? null;
      return null;
    },
    async queryCollection(collectionId, filters) {
      if (collectionId === 'students') {
        const out = [];
        for (const [id, data] of students.entries()) {
          const ok = filters.every((f) => String(data[f.field] ?? '') === String(f.value ?? ''));
          if (ok) out.push({ id, data });
        }
        return out;
      }
      return [];
    },
    async createDocument(collectionId, docId, data) {
      if (collectionId === 'studentPhotos') studentPhotos.set(docId, data);
    },
    async updateDocument(collectionId, docId, data) {
      if (collectionId === 'students') {
        students.set(docId, { ...(students.get(docId) ?? {}), ...data });
      }
    },
  };

  return { firestore, students, studentPhotos };
}

const adminAuth = { userId: 'u-admin', role: 'ADMIN', email: 'admin@biruktkd.org' };
const coachAuth = { userId: 'u-coach', role: 'COACH', email: 'coach@biruktkd.org' };
const student10001Auth = { userId: 'u-10001', role: 'STUDENT', studentId: '10001' };
const student10002Auth = { userId: 'u-10002', role: 'STUDENT', studentId: '10002' };

test('1. Magic-byte detection distinguishes JPEG, PNG, and rejects non-image payloads', () => {
  assert.equal(detectImageMimeFromBytes(SAMPLE_JPEG_BYTES), 'image/jpeg');
  assert.equal(detectImageMimeFromBytes(SAMPLE_PNG_BYTES), 'image/png');
  assert.equal(
    detectImageMimeFromBytes(new TextEncoder().encode('<svg onload=alert(1)></svg>')),
    null
  );
});

test('2. Non-ADMIN callers cannot upload or delete student passport photos (401/403)', async () => {
  const { firestore } = makeMockFirestorePhotoEnv();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';
  const b64 = Buffer.from(SAMPLE_PNG_BYTES).toString('base64');

  const unauthRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/students/10001/photo`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ photoBase64: b64 }),
    }),
    {},
    null,
    new URL(`${baseUrl}/students/10001/photo`),
    { firestore }
  );
  assert.equal(unauthRes?.status, 401);

  for (const caller of [student10001Auth, coachAuth]) {
    const res = await handleStudentPhotoAndTelegramRoutes(
      new Request(`${baseUrl}/students/10001/photo`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ photoBase64: b64 }),
      }),
      {},
      caller,
      new URL(`${baseUrl}/students/10001/photo`),
      { firestore }
    );
    assert.equal(res?.status, 403);
  }
});

test('3. Admin uploads passport photo via JSON base64, stored securely, and authorized student/staff can fetch it while other students get 403', async () => {
  const { firestore, students } = makeMockFirestorePhotoEnv();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';
  const b64 = Buffer.from(SAMPLE_PNG_BYTES).toString('base64');

  const uploadRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/students/10001/photo`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ photoBase64: b64, fileName: 'ambesa_passport.png' }),
    }),
    {},
    adminAuth,
    new URL(`${baseUrl}/students/10001/photo`),
    { firestore }
  );
  assert.equal(uploadRes?.status, 200);
  const uploadBody = await uploadRes.json();
  assert.equal(uploadBody.success, true);
  assert.equal(uploadBody.source, 'admin');
  assert.match(uploadBody.photoUrl, /\/students\/10001\/photo\?v=/);
  assert.equal(students.get('10001').photoUrl, uploadBody.photoUrl);

  // Student 10001 can read own photo via /student/me/photo
  const selfRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/student/me/photo`),
    {},
    student10001Auth,
    new URL(`${baseUrl}/student/me/photo`),
    { firestore }
  );
  assert.equal(selfRes?.status, 200);
  assert.equal(selfRes?.headers.get('Content-Type'), 'image/png');
  assert.equal(selfRes?.headers.get('X-Content-Type-Options'), 'nosniff');

  // Another student (10002) cannot fetch 10001's photo
  const otherRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/students/10001/photo`),
    {},
    student10002Auth,
    new URL(`${baseUrl}/students/10001/photo`),
    { firestore }
  );
  assert.equal(otherRes?.status, 403);
});

test('4. Spoofed non-image payload is rejected with 415', async () => {
  const { firestore } = makeMockFirestorePhotoEnv();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';
  const badB64 = Buffer.from('<script>alert(1)</script>').toString('base64');

  const res = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/admin/students/10001/photo`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ photoBase64: badB64 }),
    }),
    {},
    adminAuth,
    new URL(`${baseUrl}/admin/students/10001/photo`),
    { firestore }
  );
  assert.equal(res?.status, 415);
});

test('5. Telegram webhook rejects invalid secret token and accepts verified linked student passport photo', async () => {
  const { firestore, students } = makeMockFirestorePhotoEnv();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';
  const env = {
    TELEGRAM_BOT_TOKEN: 'bot-secret-token',
    TELEGRAM_WEBHOOK_SECRET: 'hook-secret-123',
  };

  // Wrong webhook secret -> 401
  const badSecretRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/telegram/webhook`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Telegram-Bot-Api-Secret-Token': 'wrong',
      },
      body: JSON.stringify({ message: { chat: { id: 55119988 } } }),
    }),
    env,
    null,
    new URL(`${baseUrl}/telegram/webhook`),
    { firestore }
  );
  assert.equal(badSecretRes?.status, 401);

  const sentMessages = [];
  const mockFetch = async (url, init) => {
    const strUrl = String(url);
    if (strUrl.includes('/getFile?file_id=tg-file-large')) {
      return new Response(
        JSON.stringify({ ok: true, result: { file_path: 'photos/file_42.jpg', file_size: SAMPLE_JPEG_BYTES.length } }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      );
    }
    if (strUrl.includes('/file/botbot-secret-token/photos/file_42.jpg')) {
      return new Response(SAMPLE_JPEG_BYTES, { status: 200 });
    }
    if (strUrl.includes('/sendMessage')) {
      sentMessages.push(JSON.parse(init.body));
      return new Response(JSON.stringify({ ok: true }), { status: 200 });
    }
    return new Response('Not found', { status: 404 });
  };

  const webhookRes = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/telegram/webhook`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Telegram-Bot-Api-Secret-Token': 'hook-secret-123',
      },
      body: JSON.stringify({
        message: {
          chat: { id: 55119988 },
          from: { username: 'ambesa_tkd' },
          photo: [
            { file_id: 'tg-file-small', file_size: 400 },
            { file_id: 'tg-file-large', file_size: 45000 },
          ],
        },
      }),
    }),
    env,
    null,
    new URL(`${baseUrl}/telegram/webhook`),
    { firestore, fetchFn: mockFetch }
  );

  assert.equal(webhookRes?.status, 200);
  const body = await webhookRes.json();
  assert.equal(body.success, true);
  assert.equal(body.studentId, '10001');
  assert.equal(body.source, 'telegram');
  assert.match(students.get('10001').photoUrl, /\/students\/10001\/photo\?v=/);
  assert.equal(sentMessages.length, 1);
  assert.match(sentMessages[0].text, /Passport photo updated for Ambesa Girma/);
});

test('6. Telegram webhook refuses unlinked chats instead of trusting arbitrary student IDs', async () => {
  const { firestore } = makeMockFirestorePhotoEnv();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';
  const env = {
    TELEGRAM_BOT_TOKEN: 'bot-secret-token',
    TELEGRAM_WEBHOOK_SECRET: 'hook-secret-123',
  };
  const sentMessages = [];
  const mockFetch = async (_url, init) => {
    sentMessages.push(JSON.parse(init.body));
    return new Response(JSON.stringify({ ok: true }), { status: 200 });
  };

  const res = await handleStudentPhotoAndTelegramRoutes(
    new Request(`${baseUrl}/telegram/webhook`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Telegram-Bot-Api-Secret-Token': 'hook-secret-123',
      },
      body: JSON.stringify({
        message: {
          chat: { id: 99999999 },
          caption: '10001',
          photo: [{ file_id: 'tg-file-unlinked', file_size: 1200 }],
        },
      }),
    }),
    env,
    null,
    new URL(`${baseUrl}/telegram/webhook`),
    { firestore, fetchFn: mockFetch }
  );
  assert.equal(res?.status, 200);
  const body = await res.json();
  assert.equal(body.rejected, 'unlinked_chat');
  assert.equal(sentMessages.length, 1);
  assert.match(sentMessages[0].text, /not linked/i);
});
