/**
 * Biruk Taekwondo Academy — Cloudflare Worker Enterprise Upgrade Routes
 * Server-authoritative handlers for:
 *  - Beneficiary verification & duplicate monthly fee locking (HTTP 409 Conflict)
 *  - Third-party payment submission ("Pay for Another Student")
 *  - Online Examination lifecycle (server timer, draft autosave, answer hiding, auto-grading)
 *  - Admin Exam Management, Result Grading & Publishing, Categorized Notifications
 *
 * Mount these routes inside the main Biruk Taekwondo Worker router using your existing
 * JWT verification and role-check helpers.
 */

import {
  createFirestoreRestClient,
  FirestoreWorkerEnv,
  handleFirestorePaymentRecipientRoutes,
  isValidStudentId,
} from './paymentRecipientFirestore';
import {
  handleStudentPhotoAndTelegramRoutes,
  PhotoTelegramEnv,
} from './studentPhotoTelegram';

export interface Env extends FirestoreWorkerEnv, PhotoTelegramEnv {
  DB?: D1Database;
  JWT_SECRET: string;
}

export interface AuthContext {
  userId: string;
  role:
    | 'SUPER_ADMIN'
    | 'ACADEMY_ADMIN'
    | 'ADMIN'
    | 'MASTER'
    | 'REGISTRATION_OFFICER'
    | 'COACH'
    | 'ACCOUNTANT'
    | 'STUDENT';
  studentId?: string;
  displayName?: string;
  email?: string;
}

const json = (payload: unknown, status = 200) =>
  new Response(JSON.stringify(payload), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });

const isAdmin = (auth: AuthContext) =>
  auth.role === 'ADMIN' || auth.role === 'SUPER_ADMIN' || auth.role === 'ACADEMY_ADMIN';
const canRecordAttendance = (auth: AuthContext) =>
  isAdmin(auth) || auth.role === 'MASTER' || auth.role === 'COACH';
const canManageSchedule = (auth: AuthContext) => isAdmin(auth) || auth.role === 'MASTER';
const canManageExams = (auth: AuthContext) => isAdmin(auth) || auth.role === 'MASTER';
const canViewAuditLogs = (auth: AuthContext) => isAdmin(auth) || auth.role === 'ACCOUNTANT';
const isStudent = (auth: AuthContext) => auth.role === 'STUDENT' && !!auth.studentId;

export async function handleUpgradeRoutes(
  request: Request,
  env: Env,
  auth: AuthContext | null,
  url: URL
): Promise<Response | null> {
  const path = url.pathname;
  const method = request.method.toUpperCase();

  // Public self-service endpoints (no prior auth required)
  if (method === 'POST' && path === '/student/applications' && env.DB) {
    const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
    const fullName = String(body?.fullName || body?.name || '').trim();
    const phone = String(body?.phone || '').trim();
    const dob = String(body?.dateOfBirth || '').trim();
    const gender = String(body?.gender || 'MALE').trim().toUpperCase();
    const emName = String(body?.emergencyContact || '').trim();
    const emPhone = String(body?.emergencyPhone || '').trim();
    const weightKg = body?.weightKg !== undefined ? Number(body.weightKg) : null;
    if (fullName.length < 2 || !phone || !dob || !emName || !emPhone) {
      return json({ success: false, error: 'All required application fields must be completed.' }, 400);
    }
    const appId = crypto.randomUUID();
    const nowIso = new Date().toISOString();
    await env.DB.prepare(
      `INSERT INTO notifications (
         id, recipient_student_id, category, title, message, action_route, created_by, created_at
       ) VALUES (?, NULL, 'important', ?, ?, 'applications', ?, ?)`
    )
      .bind(
        appId,
        `New Student Application: ${fullName}`,
        `Phone: ${phone} | DOB: ${dob} | Gender: ${gender}${weightKg ? ` | Weight: ${weightKg}kg` : ''}`,
        phone,
        nowIso
      )
      .run()
      .catch(() => null);
    return json({ success: true, applicationId: appId, status: 'PENDING', submittedAt: nowIso }, 201);
  }

  if (method === 'POST' && path === '/auth/forgot-password' && env.DB) {
    const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
    const identifier = String(body?.identifier || body?.studentId || body?.email || '').trim();
    if (identifier.length < 3) {
      return json({ success: false, error: 'Provide your Student ID or Email address.' }, 400);
    }
    const reqId = crypto.randomUUID();
    const nowIso = new Date().toISOString();
    await env.DB.prepare(
      `INSERT INTO password_recovery_requests (id, identifier, contact_phone, reason, status, created_at)
       VALUES (?, ?, ?, ?, 'PENDING', ?)`
    )
      .bind(reqId, identifier, String(body?.phone || '').trim(), String(body?.reason || '').trim(), nowIso)
      .run()
      .catch(() => null);
    return json({
      success: true,
      accepted: true,
      requestId: reqId,
      message: 'Recovery request logged. An academy administrator will verify your identity and reset your password.',
    });
  }

  const firestoreClient = createFirestoreRestClient(env);

  // Telegram webhook uses X-Telegram-Bot-Api-Secret-Token instead of Bearer JWT
  if (path === '/telegram/webhook') {
    const webhookRes = await handleStudentPhotoAndTelegramRoutes(
      request,
      env,
      auth,
      url,
      { firestore: firestoreClient }
    );
    if (webhookRes) return webhookRes;
  }

  // All remaining upgrade endpoints require an authenticated session
  if (!auth) {
    if (
      path.startsWith('/student/') ||
      path.startsWith('/admin/') ||
      /^\/students\/[^/]+\/photo$/.test(path)
    ) {
      return json({ success: false, error: 'Authentication required' }, 401);
    }
    return null;
  }

  // Student passport photo routes (Admin upload/delete, authorized GET)
  const photoRes = await handleStudentPhotoAndTelegramRoutes(
    request,
    env,
    auth,
    url,
    { firestore: firestoreClient }
  );
  if (photoRes) return photoRes;

  // Delegate payment recipient lookup & payment evidence to Firestore if configured
  if (firestoreClient && !env.DB) {
    const fsHandled = await handleFirestorePaymentRecipientRoutes(request, auth, url, firestoreClient);
    if (fsHandled) return fsHandled;
  }

  if (!env.DB) {
    return null;
  }

  // ---------------------------------------------------------------------------
  // 1. STUDENT: Masked Payment Recipient Lookup for "Pay for Another Student"
  // GET /student/payment-recipient?studentId=10001&ethiopianMonth=3&ethiopianYear=2019
  // GET /student/beneficiary-lookup?studentId=10001&ethiopianMonth=3&ethiopianYear=2019
  // ---------------------------------------------------------------------------
  if (method === 'GET' && (path === '/student/payment-recipient' || path === '/student/beneficiary-lookup')) {
    const targetId = (url.searchParams.get('studentId') || url.searchParams.get('id') || '').trim();
    if (!targetId) {
      return json({ success: false, error: 'Enter a Student ID to verify.' }, 400);
    }
    if (!isValidStudentId(targetId)) {
      return json(
        { success: false, error: 'Invalid Student ID format. Use 3–24 letters, numbers, "-" or "_".' },
        400
      );
    }

    const student = await env.DB.prepare(
      `SELECT student_id, full_name, belt, status FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(targetId)
      .first<{ student_id: string; full_name: string; belt: string; status: string }>();

    if (!student) {
      return json({ success: false, error: `No student found with ID ${targetId}.` }, 404);
    }

    const normalizedStatus = String(student.status || 'active').trim().toLowerCase();
    const isActive = !['inactive', 'disabled', 'suspended', 'archived', 'blocked'].includes(normalizedStatus);
    if (!isActive) {
      const inactiveMsg = `Student ${student.full_name} (${student.student_id}) is inactive and cannot receive fee payments.`;
      return json(
        {
          success: false,
          code: 'INACTIVE_STUDENT',
          error: inactiveMsg,
          recipient: {
            studentId: student.student_id,
            fullName: student.full_name,
            belt: student.belt || 'White Belt',
            status: 'inactive',
            isActive: false,
            eligibleForPayment: false,
            lockReason: inactiveMsg,
          },
        },
        422
      );
    }

    const feeRow = await env.DB.prepare(
      `SELECT current_monthly_fee AS amount, currency FROM fee_settings LIMIT 1`
    ).first<{ amount: number; currency: string }>();

    const ethMonth = Number(url.searchParams.get('ethiopianMonth')) || getCurrentEthiopianDate().month;
    const ethYear = Number(url.searchParams.get('ethiopianYear')) || getCurrentEthiopianDate().year;
    const periodLabel = `${ethiopianMonthName(ethMonth)} ${ethYear} E.C.`;

    const existing = await env.DB.prepare(
      `SELECT id, status, bank_reference, submitted_at, reviewed_at
       FROM payment_submissions
       WHERE LOWER(beneficiary_student_id) = LOWER(?)
         AND ethiopian_month = ?
         AND ethiopian_year = ?
         AND status IN ('pending', 'approved')
       ORDER BY submitted_at DESC LIMIT 1`
    )
      .bind(student.student_id, ethMonth, ethYear)
      .first<{ id: string; status: string; bank_reference: string; submitted_at: string; reviewed_at: string | null }>();

    const billingStatus = existing
      ? existing.status === 'approved'
        ? 'PAID'
        : 'PENDING'
      : 'UNPAID';

    const eligibleForPayment = billingStatus === 'UNPAID';
    const lockReason =
      billingStatus === 'PAID'
        ? `${student.full_name} has already PAID for ${periodLabel}.`
        : billingStatus === 'PENDING'
        ? `${student.full_name} already has a PENDING verification receipt for ${periodLabel}.`
        : '';

    const maskedRecipient = {
      studentId: student.student_id,
      fullName: student.full_name,
      belt: student.belt || 'White Belt',
      status: 'active',
      isActive: true,
      currentBillingPeriod: periodLabel,
      ethiopianMonth: ethMonth,
      ethiopianYear: ethYear,
      monthlyFee: feeRow?.amount ?? 0,
      currency: feeRow?.currency ?? 'ETB',
      billingStatus,
      eligibleForPayment,
      lockReason,
      existingSubmissionSummary: existing
        ? `Ref ${existing.bank_reference} (${existing.status.toUpperCase()})`
        : '',
    };

    return json({
      success: true,
      recipient: maskedRecipient,
      beneficiary: maskedRecipient,
    });
  }

  // ---------------------------------------------------------------------------
  // 2. STUDENT: Atomic Payment Submission (Self or Pay for Another Student)
  // POST /student/payment-evidence-v2 (or merge into existing POST /student/payment-evidence)
  // ---------------------------------------------------------------------------
  if (method === 'POST' && (path === '/student/payment-evidence' || path === '/student/payment-evidence-v2')) {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);

    const contentType = (request.headers.get('content-type') || '').toLowerCase();
    let body: Record<string, unknown> | null = null;
    if (contentType.includes('multipart/form-data')) {
      const form = await request.formData().catch(() => null);
      if (form) {
        body = {};
        for (const [k, v] of form.entries()) {
          if (typeof v === 'string') body[k] = v;
        }
      }
    } else {
      body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
    }
    if (!body) return json({ success: false, error: 'Invalid payment payload' }, 400);

    const beneficiaryId = String(
      body.beneficiaryStudentId || body.recipientStudentId || auth.studentId
    ).trim();
    if (!isValidStudentId(beneficiaryId)) {
      return json({ success: false, error: 'Invalid recipient Student ID format.' }, 400);
    }
    const ethMonth = Number(body.ethiopianMonth);
    const ethYear = Number(body.ethiopianYear);
    const bankReference = String(body.bankReference || body.referenceNumber || '').trim();
    const clientAmount = Number(body.amount);
    const notes = String(body.notes || '').trim();

    if (!ethMonth || ethMonth < 1 || ethMonth > 13 || !ethYear || ethYear < 2010) {
      return json({ success: false, error: 'Invalid Ethiopian billing period.' }, 400);
    }
    if (bankReference.length < 3) {
      return json({ success: false, error: 'Valid bank or transfer reference is required.' }, 400);
    }

    const beneficiary = await env.DB.prepare(
      `SELECT student_id, full_name, status FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(beneficiaryId)
      .first<{ student_id: string; full_name: string; status: string }>();

    if (!beneficiary) {
      return json({ success: false, error: `Target student ${beneficiaryId} was not found.` }, 404);
    }

    const benStatus = String(beneficiary.status || 'active').trim().toLowerCase();
    if (['inactive', 'disabled', 'suspended', 'archived', 'blocked'].includes(benStatus)) {
      return json(
        {
          success: false,
          code: 'INACTIVE_STUDENT',
          error: `Student ${beneficiary.full_name} (${beneficiary.student_id}) is inactive and cannot receive fee payments.`,
        },
        422
      );
    }

    const feeRow = await env.DB.prepare(
      `SELECT current_monthly_fee AS amount FROM fee_settings LIMIT 1`
    ).first<{ amount: number }>();
    const amount = feeRow?.amount && feeRow.amount > 0 ? feeRow.amount : clientAmount;

    const isThirdParty = beneficiary.student_id.toLowerCase() !== (auth.studentId || '').toLowerCase();
    const periodLabel = `${ethiopianMonthName(ethMonth)} ${ethYear} E.C.`;
    const nowIso = new Date().toISOString();

    // Check existing active submission for (beneficiary, year, month)
    const activeConflict = await env.DB.prepare(
      `SELECT id, status FROM payment_submissions
       WHERE LOWER(beneficiary_student_id) = LOWER(?)
         AND ethiopian_month = ?
         AND ethiopian_year = ?
         AND status IN ('pending', 'approved')
       LIMIT 1`
    )
      .bind(beneficiary.student_id, ethMonth, ethYear)
      .first<{ id: string; status: string }>();

    if (activeConflict) {
      const reason =
        activeConflict.status === 'approved'
          ? `Fee for ${periodLabel} is already PAID for ${beneficiary.full_name}. Duplicate submission blocked.`
          : `A PENDING verification receipt already exists for ${beneficiary.full_name} in ${periodLabel}.`;

      await env.DB.prepare(
        `INSERT INTO payment_audit_logs (
           id, event_type, payer_student_id, payer_name, beneficiary_student_id, beneficiary_name,
           ethiopian_month, ethiopian_year, billing_period_label, bank_reference, reason, actor_id, created_at
         ) VALUES (?, 'DUPLICATE_ATTEMPT', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(
          crypto.randomUUID(),
          auth.studentId,
          auth.displayName || auth.studentId,
          beneficiary.student_id,
          beneficiary.full_name,
          ethMonth,
          ethYear,
          periodLabel,
          bankReference,
          reason,
          auth.userId,
          nowIso
        )
        .run();

      return json({ success: false, error: reason, code: 'DUPLICATE_PERIOD_PAYMENT' }, 409);
    }

    const submissionId = crypto.randomUUID();
    try {
      await env.DB.prepare(
        `INSERT INTO payment_submissions (
           id, student_id, student_name, payer_student_id, payer_name,
           beneficiary_student_id, beneficiary_name, is_third_party,
           amount, bank_reference, ethiopian_month, ethiopian_year,
           billing_period_label, status, notes, submitted_at
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', ?, ?)`
      )
        .bind(
          submissionId,
          beneficiary.student_id,
          beneficiary.full_name,
          auth.studentId,
          auth.displayName || auth.studentId,
          beneficiary.student_id,
          beneficiary.full_name,
          isThirdParty ? 1 : 0,
          Number.isFinite(amount) ? amount : null,
          bankReference,
          ethMonth,
          ethYear,
          periodLabel,
          notes,
          nowIso
        )
        .run();
    } catch (e: unknown) {
      // Unique index idx_payments_active_period protects against concurrent double-submit races
      const msg = String(e);
      if (msg.includes('UNIQUE') || msg.includes('constraint')) {
        return json(
          {
            success: false,
            error: `Duplicate submission rejected for ${beneficiary.full_name} (${periodLabel}).`,
          },
          409
        );
      }
      throw e;
    }

    return json(
      {
        success: true,
        submission: {
          submissionId,
          studentId: beneficiary.student_id,
          studentName: beneficiary.full_name,
          payerStudentId: auth.studentId,
          payerName: auth.displayName || auth.studentId,
          beneficiaryStudentId: beneficiary.student_id,
          beneficiaryName: beneficiary.full_name,
          isThirdPartyPayment: isThirdParty,
          amount,
          currency: 'ETB',
          bankReference,
          ethiopianMonth: ethMonth,
          ethiopianYear: ethYear,
          billingPeriodLabel: periodLabel,
          status: 'pending',
          submittedAt: nowIso,
        },
      },
      201
    );
  }

  // ---------------------------------------------------------------------------
  // 3. STUDENT: Online Examinations Catalog, Start, Autosave, Submit, Results
  // ---------------------------------------------------------------------------
  if (method === 'GET' && path === '/student/exams') {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);

    const studentRow = await env.DB.prepare(
      `SELECT student_id, full_name, belt, COALESCE(training_group, '') AS training_group
       FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(auth.studentId)
      .first<{ student_id: string; full_name: string; belt: string | null; training_group: string | null }>();
    const studentBelt = String(studentRow?.belt || '');
    const studentGroup = String(studentRow?.training_group || '');

    const rows = await env.DB.prepare(
      `SELECT e.*,
              (SELECT COUNT(*) FROM exam_questions q WHERE q.exam_id = e.id) AS total_questions,
              a.id AS attempt_id,
              a.status AS attempt_status,
              a.expires_at AS attempt_expires_at,
              a.published AS result_published
       FROM examinations e
       LEFT JOIN exam_attempts a ON a.exam_id = e.id AND LOWER(a.student_id) = LOWER(?)
       WHERE e.is_published = 1 AND COALESCE(e.is_archived, 0) = 0
       ORDER BY e.start_at DESC`
    )
      .bind(auth.studentId)
      .all<Record<string, unknown>>();

    const nowMs = Date.now();
    const serverTime = new Date(nowMs).toISOString();
    const exams = (rows.results || [])
      .filter((row) =>
        !!row.attempt_id ||
        isStudentEligibleForExam(
          auth.studentId || '',
          studentBelt,
          studentGroup,
          String(row.target_belt || ''),
          String(row.eligible_groups || ''),
          String(row.eligible_student_ids || '')
        )
      )
      .map((row) => {
        const startMs = row.start_at ? Date.parse(String(row.start_at)) : 0;
        const closeMs = row.close_at ? Date.parse(String(row.close_at)) : Number.MAX_SAFE_INTEGER;
        const attemptStatus = String(row.attempt_status || '');
        const isClosed = Number(row.is_closed || 0) === 1;
        const expMs = row.attempt_expires_at ? Date.parse(String(row.attempt_expires_at)) : 0;
        const remainingSeconds = expMs > nowMs ? Math.floor((expMs - nowMs) / 1000) : 0;

        let computedStatus = 'available';
        if (attemptStatus === 'submitted' || attemptStatus === 'graded' || attemptStatus === 'expired') {
          computedStatus = 'submitted';
        } else if (attemptStatus === 'in_progress') {
          computedStatus = expMs && nowMs > expMs ? 'closed' : 'in_progress';
        } else if (isClosed) {
          computedStatus = 'closed';
        } else if (startMs && !Number.isNaN(startMs) && nowMs < startMs) {
          computedStatus = 'upcoming';
        } else if (closeMs && !Number.isNaN(closeMs) && nowMs > closeMs) {
          computedStatus = 'closed';
        }

        return {
          id: row.id,
          title: row.title,
          category: row.category,
          targetBelt: row.target_belt,
          eligibleGroups: row.eligible_groups || '',
          eligibleStudentIds: row.eligible_student_ids || '',
          instructions: row.instructions,
          startAt: row.start_at,
          closeAt: row.close_at,
          durationMinutes: row.duration_minutes,
          totalQuestions: row.total_questions,
          totalMarks: row.total_marks,
          passingMarks: row.passing_marks,
          status: computedStatus,
          isPublished: true,
          isClosed,
          isArchived: false,
          attemptId: row.attempt_id || '',
          remainingSeconds,
          serverEpochMs: nowMs,
          hasSubmittedAttempt: attemptStatus === 'submitted' || attemptStatus === 'graded' || attemptStatus === 'expired',
        };
      });

    return json({ success: true, serverTime, serverEpochMs: nowMs, exams });
  }

  // Start / Resume Attempt — NEVER returns correct_answer to student client
  const examStartMatch = path.match(/^\/student\/exams\/([^/]+)\/start$/);
  if (method === 'POST' && examStartMatch) {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);
    const examId = decodeURIComponent(examStartMatch[1]);

    const exam = await env.DB.prepare(
      `SELECT * FROM examinations WHERE id = ? AND is_published = 1 AND COALESCE(is_archived, 0) = 0 LIMIT 1`
    )
      .bind(examId)
      .first<Record<string, unknown>>();

    if (!exam) return json({ success: false, error: 'Examination not found or not published.' }, 404);
    if (Number(exam.is_closed || 0) === 1) {
      return json({ success: false, error: 'This examination has been closed by an administrator.' }, 410);
    }

    const studentRow = await env.DB.prepare(
      `SELECT belt, COALESCE(training_group, '') AS training_group
       FROM students WHERE LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(auth.studentId)
      .first<{ belt: string | null; training_group: string | null }>();
    const studentBelt = String(studentRow?.belt || '');
    const studentGroup = String(studentRow?.training_group || '');
    const targetBelt = String(exam.target_belt || '');
    const eligibleGroups = String(exam.eligible_groups || '');
    const eligibleStudentIds = String(exam.eligible_student_ids || '');
    if (!isStudentEligibleForExam(auth.studentId || '', studentBelt, studentGroup, targetBelt, eligibleGroups, eligibleStudentIds)) {
      return json(
        { success: false, error: 'You are not in the eligible group/belt rank for this examination.' },
        403
      );
    }

    const nowMs = Date.now();
    const startMs = exam.start_at ? Date.parse(String(exam.start_at)) : 0;
    const closeMs = exam.close_at ? Date.parse(String(exam.close_at)) : 0;
    if (startMs && !Number.isNaN(startMs) && nowMs < startMs) {
      return json(
        { success: false, error: `Examination window has not opened yet (opens ${String(exam.start_at)}).` },
        403
      );
    }
    if (closeMs && !Number.isNaN(closeMs) && nowMs > closeMs) {
      return json(
        { success: false, error: `Examination window closed on ${String(exam.close_at)}.` },
        410
      );
    }

    let attempt = await env.DB.prepare(
      `SELECT * FROM exam_attempts WHERE exam_id = ? AND LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(examId, auth.studentId)
      .first<Record<string, unknown>>();

    if (attempt && (attempt.status === 'submitted' || attempt.status === 'graded')) {
      return json({ success: false, error: 'You have already submitted this examination.' }, 409);
    }

    const durationMin = Number(exam.duration_minutes || 30);
    if (!attempt) {
      const attemptId = crypto.randomUUID();
      const startedAt = new Date(nowMs).toISOString();
      const rawExpiryMs = nowMs + durationMin * 60_000;
      const effectiveExpiryMs = closeMs && !Number.isNaN(closeMs) ? Math.min(rawExpiryMs, closeMs) : rawExpiryMs;
      const expiresAt = new Date(effectiveExpiryMs).toISOString();
      await env.DB.prepare(
        `INSERT INTO exam_attempts (
           id, exam_id, student_id, status, started_at, expires_at, total_marks, passing_marks
         ) VALUES (?, ?, ?, 'in_progress', ?, ?, ?, ?)`
      )
        .bind(
          attemptId,
          examId,
          auth.studentId,
          startedAt,
          expiresAt,
          Number(exam.total_marks || 100),
          Number(exam.passing_marks || 60)
        )
        .run();

      attempt = await env.DB.prepare(`SELECT * FROM exam_attempts WHERE id = ?`)
        .bind(attemptId)
        .first<Record<string, unknown>>();
    } else {
      const existingExpMs = attempt.expires_at ? Date.parse(String(attempt.expires_at)) : 0;
      if (existingExpMs && !Number.isNaN(existingExpMs) && nowMs > existingExpMs) {
        return json(
          { success: false, error: 'Your examination time limit has already expired on the server.' },
          410
        );
      }
    }

    const questionsRows = await env.DB.prepare(
      `SELECT id, order_index, question_text, question_type, options_json, marks
       FROM exam_questions
       WHERE exam_id = ?
       ORDER BY order_index ASC`
    )
      .bind(examId)
      .all<Record<string, unknown>>();

    const savedRows = await env.DB.prepare(
      `SELECT question_id, answer_text FROM exam_answers WHERE attempt_id = ?`
    )
      .bind(String(attempt!.id))
      .all<{ question_id: string; answer_text: string }>();

    const savedMap: Record<string, string> = {};
    for (const s of savedRows.results || []) {
      savedMap[s.question_id] = s.answer_text;
    }

    const expiresMs = Date.parse(String(attempt!.expires_at));
    const remainingSeconds = Math.max(0, Math.floor((expiresMs - nowMs) / 1000));

    return json({
      success: true,
      serverTime: new Date(nowMs).toISOString(),
      serverEpochMs: nowMs,
      attempt: {
        attemptId: attempt!.id,
        examId,
        startedAt: attempt!.started_at,
        expiresAt: attempt!.expires_at,
        expiresAtEpochMs: expiresMs,
        serverEpochMs: nowMs,
        remainingSeconds,
        exam: {
          id: exam.id,
          title: exam.title,
          category: exam.category,
          targetBelt: exam.target_belt,
          eligibleGroups: exam.eligible_groups || '',
          eligibleStudentIds: exam.eligible_student_ids || '',
          instructions: exam.instructions,
          durationMinutes: durationMin,
          totalQuestions: (questionsRows.results || []).length,
          totalMarks: exam.total_marks,
          passingMarks: exam.passing_marks,
          status: 'in_progress',
        },
        questions: (questionsRows.results || []).map((q) => ({
          id: q.id,
          orderIndex: q.order_index,
          questionText: q.question_text,
          type: q.question_type,
          options: JSON.parse(String(q.options_json || '[]')),
          marks: q.marks,
          selectedAnswer: savedMap[String(q.id)] || '',
        })),
        savedAnswers: savedMap,
      },
    });
  }

  // Save in-progress answers (enforces server deadline so phone clock tampering cannot extend)
  const saveAnsMatch = path.match(/^\/student\/exams\/([^/]+)\/attempts\/([^/]+)\/answers$/);
  if (method === 'PUT' && saveAnsMatch) {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);
    const attemptId = decodeURIComponent(saveAnsMatch[2]);
    const body = (await request.json().catch(() => null)) as { answers?: Record<string, string> } | null;

    const attempt = await env.DB.prepare(
      `SELECT * FROM exam_attempts WHERE id = ? AND LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(attemptId, auth.studentId)
      .first<Record<string, unknown>>();

    if (!attempt) return json({ success: false, error: 'Exam attempt not found.' }, 404);
    if (attempt.status !== 'in_progress') {
      return json({ success: false, error: 'Attempt already submitted and locked.' }, 409);
    }

    const expMs = attempt.expires_at ? Date.parse(String(attempt.expires_at)) : 0;
    if (expMs && !Number.isNaN(expMs) && Date.now() > expMs + 15_000) {
      return json({ success: false, error: 'Examination timer expired on the server.' }, 410);
    }

    const answers = body?.answers || {};
    const nowIso = new Date().toISOString();
    const stmts = Object.entries(answers).map(([questionId, answerText]) =>
      env.DB.prepare(
        `INSERT INTO exam_answers (id, attempt_id, question_id, answer_text, updated_at)
         VALUES (?, ?, ?, ?, ?)
         ON CONFLICT(attempt_id, question_id) DO UPDATE SET
           answer_text = excluded.answer_text,
           updated_at = excluded.updated_at`
      ).bind(crypto.randomUUID(), attemptId, questionId, String(answerText ?? ''), nowIso)
    );
    if (stmts.length > 0) await env.DB.batch(stmts);

    return json({ success: true, savedCount: stmts.length, savedAt: nowIso });
  }

  // Final exam submit — server-authoritative grading & deadline check
  const submitExamMatch = path.match(/^\/student\/exams\/([^/]+)\/attempts\/([^/]+)\/submit$/);
  if (method === 'POST' && submitExamMatch) {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);
    const examId = decodeURIComponent(submitExamMatch[1]);
    const attemptId = decodeURIComponent(submitExamMatch[2]);
    const body = (await request.json().catch(() => null)) as { answers?: Record<string, string> } | null;

    const attempt = await env.DB.prepare(
      `SELECT * FROM exam_attempts WHERE id = ? AND exam_id = ? AND LOWER(student_id) = LOWER(?) LIMIT 1`
    )
      .bind(attemptId, examId, auth.studentId)
      .first<Record<string, unknown>>();

    if (!attempt) return json({ success: false, error: 'Exam attempt not found.' }, 404);
    if (attempt.status === 'submitted' || attempt.status === 'graded') {
      return json({ success: false, error: 'Duplicate submission rejected: exam already submitted.' }, 409);
    }

    const nowMs = Date.now();
    const attemptExpMs = attempt.expires_at ? Date.parse(String(attempt.expires_at)) : 0;
    if (attemptExpMs && !Number.isNaN(attemptExpMs) && nowMs > attemptExpMs + 20_000) {
      return json({ success: false, error: 'Examination attempt duration expired on the server.' }, 410);
    }

    const parentExam = await env.DB.prepare(`SELECT close_at, is_closed FROM examinations WHERE id = ? LIMIT 1`)
      .bind(examId)
      .first<{ close_at: string | null; is_closed: number | null }>();
    if (Number(parentExam?.is_closed || 0) === 1) {
      return json({ success: false, error: 'Examination has been closed by an administrator.' }, 410);
    }
    const closeMs = parentExam?.close_at ? Date.parse(String(parentExam.close_at)) : 0;
    if (closeMs && !Number.isNaN(closeMs) && nowMs > closeMs + 60_000) {
      return json({ success: false, error: 'Examination closing deadline has passed.' }, 410);
    }

    const nowIso = new Date(nowMs).toISOString();
    if (body?.answers) {
      const saveStmts = Object.entries(body.answers).map(([qId, ans]) =>
        env.DB.prepare(
          `INSERT INTO exam_answers (id, attempt_id, question_id, answer_text, updated_at)
           VALUES (?, ?, ?, ?, ?)
           ON CONFLICT(attempt_id, question_id) DO UPDATE SET
             answer_text = excluded.answer_text,
             updated_at = excluded.updated_at`
        ).bind(crypto.randomUUID(), attemptId, qId, String(ans ?? ''), nowIso)
      );
      if (saveStmts.length > 0) await env.DB.batch(saveStmts);
    }

    // Score objective questions server-side
    const questions = await env.DB.prepare(
      `SELECT id, question_type, correct_answer, marks FROM exam_questions WHERE exam_id = ?`
    )
      .bind(examId)
      .all<{ id: string; question_type: string; correct_answer: string; marks: number }>();

    const answers = await env.DB.prepare(
      `SELECT question_id, answer_text FROM exam_answers WHERE attempt_id = ?`
    )
      .bind(attemptId)
      .all<{ question_id: string; answer_text: string }>();

    const answerMap = new Map((answers.results || []).map((a) => [a.question_id, a.answer_text]));
    let autoScore = 0;
    let totalMarks = 0;
    const scoreUpdates: D1PreparedStatement[] = [];

    for (const q of questions.results || []) {
      totalMarks += Number(q.marks || 1);
      const studentAns = (answerMap.get(q.id) || '').trim();
      if (q.question_type === 'MCQ' || q.question_type === 'TRUE_FALSE') {
        const correct = studentAns.toLowerCase() === q.correct_answer.trim().toLowerCase();
        const awarded = correct ? Number(q.marks || 1) : 0;
        autoScore += awarded;
        scoreUpdates.push(
          env.DB.prepare(
            `UPDATE exam_answers SET is_correct = ?, marks_awarded = ? WHERE attempt_id = ? AND question_id = ?`
          ).bind(correct ? 1 : 0, awarded, attemptId, q.id)
        );
      }
    }

    const finalTotal = totalMarks > 0 ? totalMarks : Number(attempt.total_marks || 100);
    const passingMarks = Number(attempt.passing_marks || 60);
    const percentage = finalTotal > 0 ? Math.round((autoScore / finalTotal) * 1000) / 10 : 0;
    const passed = autoScore >= passingMarks ? 1 : 0;

    if (scoreUpdates.length > 0) await env.DB.batch(scoreUpdates);

    await env.DB.prepare(
      `UPDATE exam_attempts
       SET status = 'submitted',
           submitted_at = ?,
           auto_score = ?,
           final_score = ?,
           total_marks = ?,
           percentage = ?,
           passed = ?
       WHERE id = ?`
    )
      .bind(nowIso, autoScore, autoScore, finalTotal, percentage, passed, attemptId)
      .run();

    return json({
      success: true,
      receipt: {
        attemptId,
        examId,
        submittedAt: nowIso,
        status: 'submitted',
        published: false,
        message: 'Examination submitted. Official results will appear once published by the Administrator.',
      },
    });
  }

  // Published exam results only for student
  if (method === 'GET' && path === '/student/exam-results') {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);

    const rows = await env.DB.prepare(
      `SELECT a.*, e.title AS exam_title, e.category AS exam_category, e.target_belt,
              s.full_name AS student_name
       FROM exam_attempts a
       JOIN examinations e ON e.id = a.exam_id
       JOIN students s ON LOWER(s.student_id) = LOWER(a.student_id)
       WHERE LOWER(a.student_id) = LOWER(?) AND a.published = 1
       ORDER BY a.published_at DESC`
    )
      .bind(auth.studentId)
      .all<Record<string, unknown>>();

    const results = (rows.results || []).map((r) => ({
      id: r.id,
      examTitle: r.exam_title,
      examCategory: r.exam_category,
      targetBelt: r.target_belt,
      studentName: r.student_name,
      studentId: r.student_id,
      date: r.submitted_at,
      scoreObtained: r.final_score ?? r.auto_score ?? 0,
      totalMarks: r.total_marks ?? 100,
      passingMarks: r.passing_marks ?? 60,
      percentage: r.percentage ?? 0,
      passed: Number(r.passed) === 1,
      result: Number(r.passed) === 1 ? 'PASS' : 'FAIL',
      examiner: r.published_by || 'Academy Examiner',
      examinerComments: r.examiner_comments || '',
      published: true,
      publishedAt: r.published_at || '',
    }));

    return json({ success: true, examResults: results });
  }

  // ---------------------------------------------------------------------------
  // 4. STUDENT: Notification Center & Read Tracking
  // ---------------------------------------------------------------------------
  if (method === 'GET' && path === '/student/notifications') {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);

    const rows = await env.DB.prepare(
      `SELECT n.*, nr.read_at
       FROM notifications n
       LEFT JOIN notification_reads nr
         ON nr.notification_id = n.id AND LOWER(nr.student_id) = LOWER(?)
       WHERE n.recipient_student_id IS NULL OR LOWER(n.recipient_student_id) = LOWER(?)
       ORDER BY n.created_at DESC
       LIMIT 100`
    )
      .bind(auth.studentId, auth.studentId)
      .all<Record<string, unknown>>();

    const notifications = (rows.results || []).map((n) => ({
      id: n.id,
      title: n.title,
      message: n.message,
      category: n.category || 'general',
      kind: n.category || 'general',
      timestamp: n.created_at,
      createdAt: n.created_at,
      createdBy: n.created_by || 'Academy Administration',
      isRead: !!n.read_at,
      readAt: n.read_at || '',
      actionRoute: n.action_route || '',
    }));

    return json({
      success: true,
      unreadCount: notifications.filter((n) => !n.isRead).length,
      notifications,
    });
  }

  // ---------------------------------------------------------------------------
  // 4b. STUDENT: Academy Bank Transfer Settings
  // ---------------------------------------------------------------------------
  if (method === 'GET' && path === '/student/bank-settings') {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);

    const bankRow = await env.DB.prepare(
      `SELECT bank_name, bank_account_number, bank_account_holder, updated_at FROM academy_bank_settings WHERE id = 1`
    ).first<{ bank_name: string; bank_account_number: string; bank_account_holder: string; updated_at: string }>();

    const feeRow = await env.DB.prepare(
      `SELECT current_monthly_fee AS amount, currency FROM fee_settings LIMIT 1`
    ).first<{ amount: number; currency: string }>();

    return json({
      success: true,
      bankName: bankRow?.bank_name || '',
      bankAccountNumber: bankRow?.bank_account_number || '',
      bankAccountHolder: bankRow?.bank_account_holder || '',
      updatedAt: bankRow?.updated_at || '',
      currentMonthlyFee: feeRow?.amount ?? 0,
      currency: feeRow?.currency ?? 'ETB',
    });
  }

  const readOneMatch = path.match(/^\/student\/notifications\/([^/]+)\/read$/);
  if (method === 'POST' && readOneMatch) {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);
    const notifId = decodeURIComponent(readOneMatch[1]);
    const nowIso = new Date().toISOString();
    await env.DB.prepare(
      `INSERT INTO notification_reads (notification_id, student_id, read_at)
       VALUES (?, ?, ?)
       ON CONFLICT(notification_id, student_id) DO NOTHING`
    )
      .bind(notifId, auth.studentId, nowIso)
      .run();
    return json({ success: true, notificationId: notifId, readAt: nowIso });
  }

  if (method === 'POST' && path === '/student/notifications/read-all') {
    if (!isStudent(auth)) return json({ success: false, error: 'Student access required' }, 403);
    const nowIso = new Date().toISOString();
    await env.DB.prepare(
      `INSERT OR IGNORE INTO notification_reads (notification_id, student_id, read_at)
       SELECT id, ?, ?
       FROM notifications
       WHERE recipient_student_id IS NULL OR LOWER(recipient_student_id) = LOWER(?)`
    )
      .bind(auth.studentId, nowIso, auth.studentId)
      .run();
    return json({ success: true, readAt: nowIso });
  }

  // ---------------------------------------------------------------------------
  // 5. STAFF / ADMIN OPERATIONS: Attendance, Staff, Schedule, Audit, Exams, Banks
  // ---------------------------------------------------------------------------
  if (path.startsWith('/admin/')) {
    // Attendance (Admin / Master / Coach)
    if (path === '/admin/attendance') {
      if (!canRecordAttendance(auth)) {
        return json({ success: false, error: 'Forbidden: Attendance access requires Admin, Master, or Coach role.' }, 403);
      }
      if (method === 'GET') {
        const targetDate = (url.searchParams.get('date') || '').trim();
        const rows = targetDate
          ? await env.DB.prepare(
              `SELECT * FROM attendance_records WHERE session_date = ? ORDER BY recorded_at DESC LIMIT 200`
            )
              .bind(targetDate)
              .all<Record<string, unknown>>()
          : await env.DB.prepare(`SELECT * FROM attendance_records ORDER BY session_date DESC, recorded_at DESC LIMIT 200`).all<
              Record<string, unknown>
            >();
        const attendance = (rows.results || []).map((r) => ({
          id: r.id,
          studentId: r.student_id,
          studentName: r.student_name,
          belt: r.belt,
          date: r.session_date,
          ethiopianDate: r.ethiopian_date,
          sessionName: r.session_name,
          status: r.status,
          notes: r.notes,
          recordedBy: r.recorded_by,
        }));
        return json({ success: true, attendance });
      }
      if (method === 'POST') {
        const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
        const date = String(body?.date || new Date().toISOString().slice(0, 10)).trim();
        const ethiopianDate = String(body?.ethiopianDate || '').trim();
        const sessionName = String(body?.sessionName || 'General Training').trim();
        const records = Array.isArray(body?.records) ? (body?.records as Array<Record<string, unknown>>) : [];
        if (records.length === 0) {
          return json({ success: false, error: 'No attendance records provided.' }, 400);
        }
        const nowIso = new Date().toISOString();
        const actor = auth.email || auth.userId;
        const stmts = records.map((rec) =>
          env.DB!.prepare(
            `INSERT INTO attendance_records (
               id, student_id, session_date, ethiopian_date, session_name, status, notes, recorded_by, recorded_at
             ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
             ON CONFLICT(student_id, session_date, session_name) DO UPDATE SET
               status = excluded.status,
               notes = excluded.notes,
               ethiopian_date = excluded.ethiopian_date,
               recorded_by = excluded.recorded_by,
               recorded_at = excluded.recorded_at`
          ).bind(
            crypto.randomUUID(),
            String(rec.studentId || '').trim(),
            date,
            ethiopianDate,
            sessionName,
            String(rec.status || 'PRESENT').toUpperCase(),
            String(rec.notes || '').trim(),
            actor,
            nowIso
          )
        );
        await env.DB.batch(stmts);
        return json({ success: true, savedCount: stmts.length, date, sessionName });
      }
    }

    // Staff & Coaches (Admin / Super Admin / Academy Admin only)
    if (path === '/admin/staff' || path.startsWith('/admin/staff/')) {
      if (!isAdmin(auth)) {
        return json({ success: false, error: 'Forbidden: Staff management requires Admin privileges.' }, 403);
      }
      if (method === 'GET' && path === '/admin/staff') {
        const rows = await env.DB.prepare(`SELECT * FROM staff_members ORDER BY created_at DESC`).all<
          Record<string, unknown>
        >();
        const staff = (rows.results || []).map((s) => ({
          id: s.id,
          name: s.name,
          email: s.email,
          phone: s.phone,
          role: s.role,
          specialization: s.specialization,
          isActive: Number(s.is_active) === 1,
          createdAt: s.created_at,
        }));
        return json({ success: true, staff });
      }
      if (method === 'POST' && path === '/admin/staff') {
        const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
        const name = String(body?.name || body?.displayName || '').trim();
        const email = String(body?.email || '').trim().toLowerCase();
        const role = String(body?.role || 'COACH').trim().toUpperCase();
        if (!name || !email) {
          return json({ success: false, error: 'Staff name and email are required.' }, 400);
        }
        const id = crypto.randomUUID();
        const nowIso = new Date().toISOString();
        await env.DB.prepare(
          `INSERT INTO staff_members (id, name, email, phone, role, specialization, is_active, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`
        )
          .bind(
            id,
            name,
            email,
            String(body?.phone || '').trim(),
            role,
            String(body?.specialization || '').trim(),
            body?.isActive === false ? 0 : 1,
            nowIso,
            nowIso
          )
          .run();
        return json(
          {
            success: true,
            staff: {
              id,
              name,
              email,
              phone: String(body?.phone || '').trim(),
              role,
              specialization: String(body?.specialization || '').trim(),
              isActive: body?.isActive !== false,
              createdAt: nowIso,
            },
          },
          201
        );
      }
      const staffPatchMatch = path.match(/^\/admin\/staff\/([^/]+)$/);
      if (method === 'PATCH' && staffPatchMatch) {
        const staffId = decodeURIComponent(staffPatchMatch[1]);
        const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
        const isActive = body?.isActive === false ? 0 : 1;
        const nowIso = new Date().toISOString();
        await env.DB.prepare(`UPDATE staff_members SET is_active = ?, updated_at = ? WHERE id = ?`)
          .bind(isActive, nowIso, staffId)
          .run();
        const updated = await env.DB.prepare(`SELECT * FROM staff_members WHERE id = ? LIMIT 1`)
          .bind(staffId)
          .first<Record<string, unknown>>();
        return json({
          success: true,
          staff: updated
            ? {
                id: updated.id,
                name: updated.name,
                email: updated.email,
                phone: updated.phone,
                role: updated.role,
                specialization: updated.specialization,
                isActive: Number(updated.is_active) === 1,
                createdAt: updated.created_at,
              }
            : { id: staffId, isActive: isActive === 1 },
        });
      }
    }

    // Training Schedule (Admin + Master)
    if (path === '/admin/schedule' || path.startsWith('/admin/schedule/')) {
      if (!canManageSchedule(auth)) {
        return json({ success: false, error: 'Forbidden: Schedule management requires Admin or Master role.' }, 403);
      }
      if (method === 'GET' && path === '/admin/schedule') {
        const rows = await env.DB.prepare(`SELECT * FROM training_schedule ORDER BY created_at DESC`).all<
          Record<string, unknown>
        >();
        const schedule = (rows.results || []).map((s) => ({
          id: s.id,
          dayOfWeek: s.day_of_week,
          timeRange: s.time_range,
          groupName: s.group_name,
          coach: s.coach,
          location: s.location,
        }));
        return json({ success: true, schedule });
      }
      if (method === 'POST' && path === '/admin/schedule') {
        const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
        const dayOfWeek = String(body?.dayOfWeek || '').trim();
        const timeRange = String(body?.timeRange || '').trim();
        const groupName = String(body?.groupName || '').trim();
        if (!dayOfWeek || !timeRange || !groupName) {
          return json({ success: false, error: 'Day, time range, and training group are required.' }, 400);
        }
        const id = crypto.randomUUID();
        const nowIso = new Date().toISOString();
        await env.DB.prepare(
          `INSERT INTO training_schedule (id, day_of_week, time_range, group_name, coach, location, created_by, created_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
        )
          .bind(
            id,
            dayOfWeek,
            timeRange,
            groupName,
            String(body?.coach || '').trim(),
            String(body?.location || 'Main Dojang').trim(),
            auth.email || auth.userId,
            nowIso
          )
          .run();
        return json(
          {
            success: true,
            id,
            dayOfWeek,
            timeRange,
            groupName,
            coach: String(body?.coach || '').trim(),
            location: String(body?.location || 'Main Dojang').trim(),
          },
          201
        );
      }
      const schedDelMatch = path.match(/^\/admin\/schedule\/([^/]+)$/);
      if (method === 'DELETE' && schedDelMatch) {
        const scheduleId = decodeURIComponent(schedDelMatch[1]);
        await env.DB.prepare(`DELETE FROM training_schedule WHERE id = ?`).bind(scheduleId).run();
        return json({ success: true, deletedId: scheduleId });
      }
    }

    // Admin Audit Trail (Admin + Accountant)
    if (method === 'GET' && path === '/admin/audit-logs') {
      if (!canViewAuditLogs(auth)) {
        return json({ success: false, error: 'Forbidden: Audit log access requires Admin or Accountant role.' }, 403);
      }
      const rows = await env.DB.prepare(`SELECT * FROM admin_audit_logs ORDER BY created_at DESC LIMIT 100`).all<
        Record<string, unknown>
      >();
      const logs = (rows.results || []).map((l) => ({
        id: l.id,
        timestamp: l.created_at,
        actorEmail: l.actor_email,
        actorRole: l.actor_role,
        action: l.action,
        targetType: l.target_type,
        targetId: l.target_id,
        details: l.details,
      }));
      return json({ success: true, logs });
    }

    // Remaining admin routes require Admin (or Master for exams)
    if (path.startsWith('/admin/exams') && !canManageExams(auth)) {
      return json({ success: false, error: 'Forbidden: Examination management requires Admin or Master role.' }, 403);
    }
    if (!path.startsWith('/admin/exams') && !isAdmin(auth)) {
      return json({ success: false, error: 'Forbidden: ADMIN role required.' }, 403);
    }

    if (method === 'GET' && path === '/admin/payment-audit/duplicates') {
      const logs = await env.DB.prepare(
        `SELECT * FROM payment_audit_logs
         WHERE event_type = 'DUPLICATE_ATTEMPT'
         ORDER BY created_at DESC LIMIT 100`
      ).all<Record<string, unknown>>();
      return json({ success: true, logs: logs.results || [] });
    }

    if (method === 'GET' && path === '/admin/exams') {
      const exams = await env.DB.prepare(
        `SELECT e.*,
                (SELECT COUNT(*) FROM exam_questions q WHERE q.exam_id = e.id) AS total_questions,
                (SELECT COUNT(*) FROM exam_attempts a WHERE a.exam_id = e.id) AS attempt_count,
                (SELECT COUNT(*) FROM exam_attempts a WHERE a.exam_id = e.id AND a.status IN ('submitted','graded')) AS submitted_count,
                (SELECT COUNT(*) FROM exam_attempts a WHERE a.exam_id = e.id AND a.status = 'in_progress') AS in_progress_count
         FROM examinations e
         WHERE COALESCE(e.is_archived, 0) = 0
         ORDER BY e.created_at DESC`
      ).all<Record<string, unknown>>();
      return json({ success: true, exams: exams.results || [] });
    }

    if (method === 'POST' && path === '/admin/exams') {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body || !String(body.title || '').trim()) {
        return json({ success: false, error: 'Exam title is required.' }, 400);
      }
      const id = crypto.randomUUID();
      const nowIso = new Date().toISOString();
      await env.DB.prepare(
        `INSERT INTO examinations (
           id, title, category, target_belt, eligible_groups, eligible_student_ids, instructions, start_at, close_at,
           duration_minutes, total_marks, passing_marks, is_published, is_closed, is_archived, created_by, created_at, updated_at
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?)`
      )
        .bind(
          id,
          String(body.title).trim(),
          String(body.category || 'Belt Theory').trim(),
          String(body.targetBelt || '').trim(),
          String(body.eligibleGroups || '').trim(),
          String(body.eligibleStudentIds || '').trim(),
          String(body.instructions || '').trim(),
          String(body.startAt || '').trim(),
          String(body.closeAt || '').trim(),
          Number(body.durationMinutes || 30),
          Number(body.totalMarks || 100),
          Number(body.passingMarks || 60),
          body.isPublished ? 1 : 0,
          body.isClosed ? 1 : 0,
          auth.email || auth.userId,
          nowIso,
          nowIso
        )
        .run();
      const created = await env.DB.prepare(`SELECT * FROM examinations WHERE id = ? LIMIT 1`)
        .bind(id)
        .first<Record<string, unknown>>();
      return json({ success: true, id, title: body.title, exam: created || { id, title: body.title } }, 201);
    }

    const updateExamMatch = path.match(/^\/admin\/exams\/([^/]+)$/);
    if (method === 'PATCH' && updateExamMatch) {
      const examId = decodeURIComponent(updateExamMatch[1]);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body || !String(body.title || '').trim()) {
        return json({ success: false, error: 'Exam title is required.' }, 400);
      }
      const nowIso = new Date().toISOString();
      await env.DB.prepare(
        `UPDATE examinations
         SET title = ?,
             category = ?,
             target_belt = ?,
             eligible_groups = ?,
             eligible_student_ids = ?,
             instructions = ?,
             start_at = ?,
             close_at = ?,
             duration_minutes = ?,
             total_marks = ?,
             passing_marks = ?,
             is_published = ?,
             is_closed = ?,
             updated_at = ?
         WHERE id = ?`
      )
        .bind(
          String(body.title).trim(),
          String(body.category || 'Belt Theory').trim(),
          String(body.targetBelt || '').trim(),
          String(body.eligibleGroups || '').trim(),
          String(body.eligibleStudentIds || '').trim(),
          String(body.instructions || '').trim(),
          String(body.startAt || '').trim(),
          String(body.closeAt || '').trim(),
          Number(body.durationMinutes || 30),
          Number(body.totalMarks || 100),
          Number(body.passingMarks || 60),
          body.isPublished ? 1 : 0,
          body.isClosed ? 1 : 0,
          nowIso,
          examId
        )
        .run();

      const updated = await env.DB.prepare(
        `SELECT e.*, (SELECT COUNT(*) FROM exam_questions q WHERE q.exam_id = e.id) AS total_questions
         FROM examinations e WHERE e.id = ? LIMIT 1`
      )
        .bind(examId)
        .first<Record<string, unknown>>();
      return json({ success: true, exam: updated || { id: examId, title: body.title } });
    }

    if (method === 'DELETE' && updateExamMatch) {
      const examId = decodeURIComponent(updateExamMatch[1]);
      const attemptsRow = await env.DB.prepare(
        `SELECT COUNT(*) AS cnt FROM exam_attempts WHERE exam_id = ?`
      )
        .bind(examId)
        .first<{ cnt: number }>();
      if (Number(attemptsRow?.cnt || 0) > 0) {
        await env.DB.prepare(
          `UPDATE examinations SET is_archived = 1, is_published = 0, is_closed = 1, updated_at = ? WHERE id = ?`
        )
          .bind(new Date().toISOString(), examId)
          .run();
        return json({ success: true, examId, archived: true, deleted: false });
      }
      await env.DB.prepare(`DELETE FROM exam_questions WHERE exam_id = ?`).bind(examId).run();
      await env.DB.prepare(`DELETE FROM examinations WHERE id = ?`).bind(examId).run();
      return json({ success: true, examId, archived: false, deleted: true });
    }

    const archiveExamMatch = path.match(/^\/admin\/exams\/([^/]+)\/archive$/);
    if (method === 'POST' && archiveExamMatch) {
      const examId = decodeURIComponent(archiveExamMatch[1]);
      const body = (await request.json().catch(() => null)) as { archived?: boolean } | null;
      const archived = body?.archived !== false ? 1 : 0;
      await env.DB.prepare(
        `UPDATE examinations SET is_archived = ?, is_published = CASE WHEN ? = 1 THEN 0 ELSE is_published END, updated_at = ? WHERE id = ?`
      )
        .bind(archived, archived, new Date().toISOString(), examId)
        .run();
      return json({ success: true, examId, isArchived: archived === 1 });
    }

    const openCloseMatch = path.match(/^\/admin\/exams\/([^/]+)\/(open|close)$/);
    if (method === 'POST' && openCloseMatch) {
      const examId = decodeURIComponent(openCloseMatch[1]);
      const action = openCloseMatch[2];
      const closedVal = action === 'close' ? 1 : 0;
      await env.DB.prepare(`UPDATE examinations SET is_closed = ?, updated_at = ? WHERE id = ?`)
        .bind(closedVal, new Date().toISOString(), examId)
        .run();
      return json({ success: true, examId, isClosed: closedVal === 1 });
    }

    const questionsMatch = path.match(/^\/admin\/exams\/([^/]+)\/questions$/);
    if (method === 'GET' && questionsMatch) {
      const examId = decodeURIComponent(questionsMatch[1]);
      const rows = await env.DB.prepare(
        `SELECT id, exam_id, order_index, question_text, question_type, options_json, correct_answer, marks
         FROM exam_questions WHERE exam_id = ? ORDER BY order_index ASC, created_at ASC`
      )
        .bind(examId)
        .all<Record<string, unknown>>();
      const questions = (rows.results || []).map((q) => ({
        id: q.id,
        examId: q.exam_id,
        orderIndex: q.order_index,
        questionText: q.question_text,
        type: q.question_type,
        options: JSON.parse(String(q.options_json || '[]')),
        correctAnswer: q.correct_answer,
        marks: q.marks,
      }));
      return json({ success: true, questions });
    }

    if (method === 'POST' && questionsMatch) {
      const examId = decodeURIComponent(questionsMatch[1]);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body || !String(body.questionText || '').trim()) {
        return json({ success: false, error: 'Question text is required.' }, 400);
      }
      const qId = crypto.randomUUID();
      const nowIso = new Date().toISOString();
      await env.DB.prepare(
        `INSERT INTO exam_questions (
           id, exam_id, order_index, question_text, question_type, options_json, correct_answer, marks, created_at
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(
          qId,
          examId,
          Number(body.orderIndex || 0),
          String(body.questionText).trim(),
          String(body.type || 'MCQ').toUpperCase(),
          JSON.stringify(Array.isArray(body.options) ? body.options : []),
          String(body.correctAnswer || '').trim(),
          Number(body.marks || 1),
          nowIso
        )
        .run();
      return json({
        success: true,
        id: qId,
        question: {
          id: qId,
          examId,
          orderIndex: Number(body.orderIndex || 0),
          questionText: String(body.questionText).trim(),
          type: String(body.type || 'MCQ').toUpperCase(),
          options: Array.isArray(body.options) ? body.options : [],
          correctAnswer: String(body.correctAnswer || '').trim(),
          marks: Number(body.marks || 1),
        },
      }, 201);
    }

    const questionItemMatch = path.match(/^\/admin\/exams\/([^/]+)\/questions\/([^/]+)$/);
    if ((method === 'PATCH' || method === 'PUT') && questionItemMatch) {
      const examId = decodeURIComponent(questionItemMatch[1]);
      const questionId = decodeURIComponent(questionItemMatch[2]);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body || !String(body.questionText || '').trim()) {
        return json({ success: false, error: 'Question text is required.' }, 400);
      }
      await env.DB.prepare(
        `UPDATE exam_questions
         SET question_text = ?,
             question_type = ?,
             options_json = ?,
             correct_answer = ?,
             marks = ?,
             order_index = COALESCE(?, order_index)
         WHERE id = ? AND exam_id = ?`
      )
        .bind(
          String(body.questionText).trim(),
          String(body.type || 'MCQ').toUpperCase(),
          JSON.stringify(Array.isArray(body.options) ? body.options : []),
          String(body.correctAnswer || '').trim(),
          Number(body.marks || 1),
          body.orderIndex !== undefined ? Number(body.orderIndex) : null,
          questionId,
          examId
        )
        .run();
      return json({
        success: true,
        question: {
          id: questionId,
          examId,
          orderIndex: Number(body.orderIndex || 1),
          questionText: String(body.questionText).trim(),
          type: String(body.type || 'MCQ').toUpperCase(),
          options: Array.isArray(body.options) ? body.options : [],
          correctAnswer: String(body.correctAnswer || '').trim(),
          marks: Number(body.marks || 1),
        },
      });
    }

    if (method === 'DELETE' && questionItemMatch) {
      const examId = decodeURIComponent(questionItemMatch[1]);
      const questionId = decodeURIComponent(questionItemMatch[2]);
      await env.DB.prepare(`DELETE FROM exam_questions WHERE id = ? AND exam_id = ?`)
        .bind(questionId, examId)
        .run();
      return json({ success: true, deletedId: questionId });
    }

    const publishExamMatch = path.match(/^\/admin\/exams\/([^/]+)\/publish$/);
    if (method === 'POST' && publishExamMatch) {
      const examId = decodeURIComponent(publishExamMatch[1]);
      const body = (await request.json().catch(() => null)) as { published?: boolean } | null;
      const published = body?.published !== false ? 1 : 0;
      await env.DB.prepare(`UPDATE examinations SET is_published = ?, updated_at = ? WHERE id = ?`)
        .bind(published, new Date().toISOString(), examId)
        .run();
      return json({ success: true, examId, isPublished: published === 1 });
    }

    const attemptsListMatch = path.match(/^\/admin\/exams\/([^/]+)\/attempts$/);
    if (method === 'GET' && attemptsListMatch) {
      const examId = decodeURIComponent(attemptsListMatch[1]);
      const examRow = await env.DB.prepare(`SELECT * FROM examinations WHERE id = ? LIMIT 1`)
        .bind(examId)
        .first<Record<string, unknown>>();
      const rows = await env.DB.prepare(
        `SELECT a.*, s.full_name AS student_name
         FROM exam_attempts a
         JOIN students s ON LOWER(s.student_id) = LOWER(a.student_id)
         WHERE a.exam_id = ?
         ORDER BY COALESCE(a.submitted_at, a.started_at) DESC`
      )
        .bind(examId)
        .all<Record<string, unknown>>();
      const attempts = rows.results || [];
      const studentsRows = await env.DB.prepare(
        `SELECT student_id, full_name, belt, COALESCE(training_group, '') AS training_group
         FROM students WHERE LOWER(COALESCE(status, 'active')) = 'active'`
      ).all<{ student_id: string; full_name: string; belt: string | null; training_group: string | null }>();
      const allStudents = studentsRows.results || [];
      const attemptedIds = new Set(attempts.map((a) => String(a.student_id || '').toLowerCase()));
      const eligibleStudents = examRow
        ? allStudents.filter((s) =>
            isStudentEligibleForExam(
              s.student_id,
              String(s.belt || ''),
              String(s.training_group || ''),
              String(examRow.target_belt || ''),
              String(examRow.eligible_groups || ''),
              String(examRow.eligible_student_ids || '')
            )
          )
        : allStudents;
      const nonParticipants = eligibleStudents
        .filter((s) => !attemptedIds.has(s.student_id.toLowerCase()))
        .map((s) => ({
          studentId: s.student_id,
          fullName: s.full_name,
          belt: s.belt || '',
          trainingGroup: s.training_group || '',
        }));
      const submittedAttempts = attempts.filter((a) => a.status === 'submitted' || a.status === 'graded');
      const inProgressCount = attempts.filter((a) => a.status === 'in_progress').length;
      const passedCount = submittedAttempts.filter((a) => Number(a.passed) === 1).length;
      const failedCount = submittedAttempts.filter((a) => Number(a.passed) === 0).length;

      return json({
        success: true,
        attempts,
        monitoring: {
          examId,
          totalRegistered: allStudents.length,
          eligibleCount: eligibleStudents.length,
          startedCount: attempts.length,
          inProgressCount,
          submittedCount: submittedAttempts.length,
          notParticipatedCount: nonParticipants.length,
          passedCount,
          failedCount,
          nonParticipants,
        },
      });
    }

    const publishResultsMatch = path.match(/^\/admin\/exams\/([^/]+)\/publish-results$/);
    if (method === 'POST' && publishResultsMatch) {
      const examId = decodeURIComponent(publishResultsMatch[1]);
      const examWindow = await env.DB.prepare(`SELECT title, close_at, is_closed FROM examinations WHERE id = ? LIMIT 1`)
        .bind(examId)
        .first<{ title: string | null; close_at: string | null; is_closed: number | null }>();
      const closeMs = examWindow?.close_at ? Date.parse(String(examWindow.close_at)) : 0;
      if (Number(examWindow?.is_closed || 0) !== 1 && closeMs && !Number.isNaN(closeMs) && Date.now() < closeMs) {
        return json(
          {
            success: false,
            error: `Examination results can only be released after the exam closes (${String(examWindow?.close_at)}).`,
          },
          409
        );
      }
      const nowIso = new Date().toISOString();
      const unpub = await env.DB.prepare(
        `SELECT id, student_id, COALESCE(final_score, auto_score) AS score, total_marks, passed
         FROM exam_attempts
         WHERE exam_id = ? AND status IN ('submitted','graded') AND COALESCE(published, 0) = 0`
      )
        .bind(examId)
        .all<{ id: string; student_id: string; score: number; total_marks: number; passed: number }>();

      const actor = auth.displayName || auth.email || 'Administrator';
      await env.DB.prepare(
        `UPDATE exam_attempts
         SET status = 'graded',
             final_score = COALESCE(final_score, auto_score),
             published = 1,
             published_at = ?,
             published_by = ?
         WHERE exam_id = ? AND status IN ('submitted','graded')`
      )
        .bind(nowIso, actor, examId)
        .run();

      const notifStmts = (unpub.results || []).map((r) =>
        env.DB.prepare(
          `INSERT INTO notifications (
             id, recipient_student_id, category, title, message, action_route, created_by, created_at
           ) VALUES (?, ?, 'exam_result', ?, ?, 'student_exam_results', ?, ?)`
        ).bind(
          crypto.randomUUID(),
          r.student_id,
          `${examWindow?.title || 'Examination'} Result Published`,
          `Your official score (${r.score}/${r.total_marks} - ${Number(r.passed) === 1 ? 'PASS' : 'FAIL'}) has been published.`,
          auth.email || auth.userId,
          nowIso
        )
      );
      if (notifStmts.length > 0) await env.DB.batch(notifStmts);

      return json({ success: true, examId, publishedCount: (unpub.results || []).length });
    }

    const gradePublishMatch = path.match(/^\/admin\/exam-attempts\/([^/]+)\/grade-publish$/);
    if (method === 'POST' && gradePublishMatch) {
      const attemptId = decodeURIComponent(gradePublishMatch[1]);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const attempt = await env.DB.prepare(`SELECT * FROM exam_attempts WHERE id = ? LIMIT 1`)
        .bind(attemptId)
        .first<Record<string, unknown>>();

      if (!attempt) return json({ success: false, error: 'Exam attempt not found.' }, 404);

      const wantsPublish = body?.publish !== false;
      if (wantsPublish) {
        const examWindow = await env.DB.prepare(`SELECT close_at, is_closed FROM examinations WHERE id = ? LIMIT 1`)
          .bind(String(attempt.exam_id))
          .first<{ close_at: string | null; is_closed: number | null }>();
        const closeMs = examWindow?.close_at ? Date.parse(String(examWindow.close_at)) : 0;
        if (Number(examWindow?.is_closed || 0) !== 1 && closeMs && !Number.isNaN(closeMs) && Date.now() < closeMs) {
          return json(
            {
              success: false,
              error: `Examination results can only be released after the exam closes (${String(examWindow?.close_at)}).`,
            },
            409
          );
        }
      }

      const finalScore =
        body?.scoreObtained !== undefined ? Number(body.scoreObtained) : Number(attempt.auto_score || 0);
      const totalMarks = Number(attempt.total_marks || 100);
      const passingMarks = Number(attempt.passing_marks || 60);
      const percentage = totalMarks > 0 ? Math.round((finalScore / totalMarks) * 1000) / 10 : 0;
      const passed = finalScore >= passingMarks ? 1 : 0;
      const comments = String(body?.examinerComments || '').trim();
      const published = body?.publish !== false ? 1 : 0;
      const nowIso = new Date().toISOString();

      await env.DB.prepare(
        `UPDATE exam_attempts
         SET status = 'graded',
             final_score = ?,
             percentage = ?,
             passed = ?,
             examiner_comments = ?,
             published = ?,
             published_at = CASE WHEN ? = 1 THEN ? ELSE published_at END,
             published_by = ?
         WHERE id = ?`
      )
        .bind(
          finalScore,
          percentage,
          passed,
          comments,
          published,
          published,
          nowIso,
          auth.displayName || auth.email || 'Administrator',
          attemptId
        )
        .run();

      if (published === 1) {
        await env.DB.prepare(
          `INSERT INTO notifications (
             id, recipient_student_id, category, title, message, action_route, created_by, created_at
           ) VALUES (?, ?, 'exam_result', ?, ?, 'student_exam_results', ?, ?)`
        )
          .bind(
            crypto.randomUUID(),
            attempt.student_id,
            'Examination Result Published',
            `Your official examination score (${finalScore}/${totalMarks} - ${passed ? 'PASS' : 'FAIL'}) has been published.`,
            auth.email || auth.userId,
            nowIso
          )
          .run();
      }

      return json({ success: true, attemptId, finalScore, percentage, passed: passed === 1, published: published === 1 });
    }

    if (method === 'POST' && path === '/admin/notifications') {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const title = String(body?.title || '').trim();
      const message = String(body?.message || '').trim();
      if (!title || !message) {
        return json({ success: false, error: 'Notification title and message are required.' }, 400);
      }
      const id = crypto.randomUUID();
      const nowIso = new Date().toISOString();
      const recipient = body?.recipientStudentId ? String(body.recipientStudentId).trim() : null;
      await env.DB.prepare(
        `INSERT INTO notifications (
           id, recipient_student_id, category, title, message, action_route, created_by, created_at
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(
          id,
          recipient,
          String(body?.category || 'general').toLowerCase(),
          title,
          message,
          String(body?.actionRoute || ''),
          auth.email || auth.userId,
          nowIso
        )
        .run();
      return json({
        success: true,
        id,
        title,
        message,
        category: String(body?.category || 'general').toLowerCase(),
        createdAt: nowIso,
        createdBy: auth.email || auth.userId,
      }, 201);
    }

    if (method === 'GET' && path === '/admin/bank-settings') {
      const bankRow = await env.DB.prepare(
        `SELECT bank_name, bank_account_number, bank_account_holder, updated_by, updated_at FROM academy_bank_settings WHERE id = 1`
      ).first<{ bank_name: string; bank_account_number: string; bank_account_holder: string; updated_by: string; updated_at: string }>();
      const feeRow = await env.DB.prepare(
        `SELECT current_monthly_fee AS amount, currency FROM fee_settings LIMIT 1`
      ).first<{ amount: number; currency: string }>();

      return json({
        success: true,
        bankName: bankRow?.bank_name || '',
        bankAccountNumber: bankRow?.bank_account_number || '',
        bankAccountHolder: bankRow?.bank_account_holder || '',
        updatedBy: bankRow?.updated_by || '',
        updatedAt: bankRow?.updated_at || '',
        currentMonthlyFee: feeRow?.amount ?? 0,
        currency: feeRow?.currency ?? 'ETB',
      });
    }

    if (method === 'PATCH' && path === '/admin/bank-settings') {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const bankName = String(body?.bankName || body?.bank_name || '').trim();
      const bankAccountNumber = String(body?.bankAccountNumber || body?.bank_account_number || '').trim();
      const bankAccountHolder = String(body?.bankAccountHolder || body?.bank_account_holder || '').trim();
      if (!bankName || !bankAccountNumber) {
        return json({ success: false, error: 'Bank name and bank account number are required.' }, 400);
      }
      const nowIso = new Date().toISOString();
      const actor = auth.email || auth.userId;
      await env.DB.prepare(
        `INSERT INTO academy_bank_settings (id, bank_name, bank_account_number, bank_account_holder, updated_by, updated_at)
         VALUES (1, ?, ?, ?, ?, ?)
         ON CONFLICT(id) DO UPDATE SET
           bank_name = excluded.bank_name,
           bank_account_number = excluded.bank_account_number,
           bank_account_holder = excluded.bank_account_holder,
           updated_by = excluded.updated_by,
           updated_at = excluded.updated_at`
      )
        .bind(bankName, bankAccountNumber, bankAccountHolder, actor, nowIso)
        .run();

      return json({
        success: true,
        bankName,
        bankAccountNumber,
        bankAccountHolder,
        updatedBy: actor,
        updatedAt: nowIso,
      });
    }
  }

  return null;
}

function ethiopianMonthName(month: number): string {
  const names: Record<number, string> = {
    1: 'Meskerem',
    2: 'Tikimt',
    3: 'Hidar',
    4: 'Tahsas',
    5: 'Tir',
    6: 'Yekatit',
    7: 'Megabit',
    8: 'Miazia',
    9: 'Ginbot',
    10: 'Sene',
    11: 'Hamle',
    12: 'Nehase',
    13: 'Pagume',
  };
  return names[month] || `Month ${month}`;
}

function getCurrentEthiopianDate(): { month: number; year: number } {
  // Fallback approximation if caller does not pass Ethiopian billing period query params
  const now = new Date();
  const year = now.getUTCFullYear() - (now.getUTCMonth() < 8 ? 8 : 7);
  const month = ((now.getUTCMonth() + 4) % 12) + 1;
  return { month, year };
}

function isBeltEligible(studentBelt: string, targetBelt: string): boolean {
  const target = targetBelt.trim().toLowerCase();
  if (!target || target === 'all' || target === 'all belts' || target === 'any') {
    return true;
  }
  const student = studentBelt.trim().toLowerCase();
  if (!student) return true;
  const normStudent = student.replace(/\s*belt$/, '').trim();
  const tokens = target
    .split(/[,;|]/)
    .map((t) => t.trim())
    .filter(Boolean);
  return tokens.some((tok) => {
    const normTok = tok.replace(/\s*belt$/, '').trim();
    return normTok === normStudent || tok.includes(normStudent) || student.includes(normTok);
  });
}

function isStudentEligibleForExam(
  studentId: string,
  studentBelt: string,
  studentGroup: string,
  targetBelt: string,
  eligibleGroups: string,
  eligibleStudentIds: string
): boolean {
  const explicitIds = eligibleStudentIds
    .split(/[\s,;]+/)
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  if (explicitIds.length > 0) {
    return explicitIds.includes(studentId.trim().toLowerCase());
  }
  const groups = eligibleGroups
    .split(/[,;|]/)
    .map((g) => g.trim().toLowerCase())
    .filter((g) => g && g !== 'all' && g !== 'all groups');
  if (groups.length > 0 && studentGroup.trim()) {
    const sg = studentGroup.trim().toLowerCase();
    if (!groups.some((g) => sg === g || sg.includes(g) || g.includes(sg))) {
      return false;
    }
  }
  return isBeltEligible(studentBelt, targetBelt);
}

/**
 * Generates sequential, permanent, non-reusable 6-digit student IDs starting at 100001.
 * Even when students become INACTIVE or TERMINATED, their ID is never reclaimed.
 */
export async function allocatePermanentStudentId(db: D1Database): Promise<string> {
  await db
    .prepare(
      `INSERT OR IGNORE INTO academy_counters (counter_key, next_value)
       VALUES ('student_id_6digit', 100001)`
    )
    .run();
  const row = await db
    .prepare(
      `UPDATE academy_counters
       SET next_value = next_value + 1
       WHERE counter_key = 'student_id_6digit'
       RETURNING next_value - 1 AS allocated`
    )
    .first<{ allocated: number }>();
  const num = Math.max(100001, Number(row?.allocated || 100001));
  return String(num).padStart(6, '0');
}

