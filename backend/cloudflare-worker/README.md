# Biruk Taekwondo Academy — Cloudflare Worker Backend Reference

This directory contains the Cloudflare Worker route handlers and database schemas matching the Android application.

> **Important:** The production Cloudflare Worker (`https://biruk-taekwondo-api.biruktesfa8181.workers.dev`) is hosted externally to this Android workspace. Deploy the updated TypeScript handlers to your Cloudflare Worker project so students can verify payment recipients via `/student/payment-recipient` while keeping `/students` and `/students/:id` strictly restricted to admins/staff.

## Mounting in Your Live Cloudflare Worker

### Option A: Firebase Auth + Firestore Worker (Live Production Architecture)
Mount `handleFirestorePaymentRecipientRoutes` inside your Worker fetch handler after verifying **either** a student auth token (the same auth used by `GET /student/me`) **or** an admin/staff Firebase ID token, passing `{ userId, studentId, role }` as `authContext` (do not restrict `authContext` to admin-only tokens or student callers will receive `401`):

```ts
import {
  createFirestoreRestClient,
  handleFirestorePaymentRecipientRoutes,
} from './paymentRecipientFirestore';

const firestore = createFirestoreRestClient(env);
if (firestore) {
  const recipientRes = await handleFirestorePaymentRecipientRoutes(
    request,
    authContext,
    url,
    firestore
  );
  if (recipientRes) return recipientRes;
}
```

### Option B: Cloudflare D1 Worker
1. Apply SQL migration:
   ```bash
   wrangler d1 execute biruk-taekwondo-db --remote --file=migrations/001_enterprise_upgrade.sql
   ```
2. Mount `handleUpgradeRoutes`:
   ```ts
   import { handleUpgradeRoutes } from './upgradeRoutes';

   const upgraded = await handleUpgradeRoutes(request, env, authContext, url);
   if (upgraded) return upgraded;
   ```

## Security & Authority Guarantees Implemented Server-Side
- **`GET /student/payment-recipient`** (and alias `/student/beneficiary-lookup`):
  - Requires valid Firebase / Worker authentication (`401` if unauthenticated).
  - Validates Student ID format (`^[A-Za-z0-9_-]{3,24}$`, returning `400` if empty or invalid).
  - Returns ONLY masked non-PII verification fields (`studentId`, `fullName`, `belt`, `status`, `isActive`, `monthlyFee`, `currency`, `billingStatus`, `eligibleForPayment`). Never exposes phone, email, DOB, emergency contacts, or password hashes.
  - Rejects nonexistent students (`404`) and inactive students (`422 INACTIVE_STUDENT`).
  - Leaves existing `/students` and `/students/:id` admin/staff authorization untouched.
- **`POST /student/payment-attempts`**:
  - Requires an authenticated student and an active beneficiary student.
  - Requires the configured active CBE destination to match account `100022659078`, account name `Biruk World Taekwondo Academy`, and provider CBE. If Firestore does not match, the API returns `503 CBE_PAYMENT_CONFIGURATION_INVALID` and does not create an attempt.
  - Creates a server-issued payment attempt with a 30-minute expiry, Ethiopian billing period, authoritative fee, and a snapshot of the approved CBE destination.
- **`GET /student/bank-settings`**:
  - Returns only the approved CBE destination to the student workflow. When the stored destination is not verified, it returns no usable payment account and `paymentConfigurationValid: false`.
- **`POST /student/payment-evidence`**:
  - Supports both `multipart/form-data` and JSON and requires the server-issued `paymentAttemptId`.
  - Derives `payerStudentId` strictly from the authenticated caller (`auth.studentId`) and matches the receipt to the attempt's payer, beneficiary, Ethiopian billing period, and 30-minute validity window.
  - Rejects inactive (`422`) and nonexistent (`404`) recipients, prevents duplicate active period payments (`409`), and initializes submitted records as `pending` for authorized admin verification.
  - Uses the payment attempt ID as the submission document ID and marks the attempt `submitted`, preventing a second receipt from the same attempt.
- The student payment workflow does not use Telegram. Students view the CBE details in the app, transfer through CBE, and submit the receipt in the app. Telegram webhook/photo code is retained separately as a legacy photo-ingestion path until native student and admin photo workflows are fully verified; it is not required for payment.
- **Exams & Admin RBAC**:
  - `POST /student/exams/:examId/start` never includes `correct_answer` fields; grading runs server-side upon submit, and `/student/exam-results` returns rows only where `published = 1`.
  - All `/admin/*` endpoints strictly enforce `auth.role === 'ADMIN'` and return `403 Forbidden` otherwise.
- **Student Passport Photos & Telegram Bot Webhook (`migrations/003_student_passport_photos.sql`)**:
  - Configure Cloudflare Worker secrets: `TELEGRAM_BOT_TOKEN` and `TELEGRAM_WEBHOOK_SECRET` (never placed in Android source code).
  - Register your webhook: `https://api.telegram.org/bot<TOKEN>/setWebhook?url=https://biruk-taekwondo-api.biruktesfa8181.workers.dev/telegram/webhook&secret_token=<TELEGRAM_WEBHOOK_SECRET>`.
  - `POST /students/:studentId/photo` and `/admin/students/:studentId/photo` allow Admins only to attach/replace passport photos (`image/jpeg`, `image/png`, `image/webp`, <= 5 MB) validated by file magic bytes.
  - `POST /telegram/webhook` validates `X-Telegram-Bot-Api-Secret-Token`, accepts passport photos only from chats linked to a student record (or redeemed via `/pair <CODE>`), downloads via Telegram `getFile`, updates `students.photo_url` (`photoUrl`), and notifies the student.
  - `GET /students/:studentId/photo` and `GET /student/me/photo` return the photo exclusively to authorized staff or the matching student.

