/**
 * Biruk Taekwondo Academy — Firestore Payment Recipient Lookup & Submission Handler
 *
 * Designed for the live Firebase Auth + Firestore Cloudflare Worker
 * (https://biruk-taekwondo-api.biruktesfa8181.workers.dev).
 *
 * Security guarantees:
 *  - Requires a verified Firebase ID token / Worker AuthContext on every request.
 *  - Validates Student ID format before querying Firestore.
 *  - Leaves /students and /students/:id admin/staff authorization untouched.
 *  - Returns ONLY masked recipient fields (studentId, fullName, belt, status,
 *    isActive, monthlyFee, currency, billing period & eligibility) — never PII
 *    (phone, email, DOB, emergency contact, notes, or password hashes).
 *  - Rejects nonexistent (404) and inactive (422 INACTIVE_STUDENT) recipients.
 *  - Derives payerStudentId exclusively from the authenticated caller on submit.
 */

export interface FirestoreWorkerEnv {
  FIREBASE_PROJECT_ID?: string;
  FIREBASE_API_KEY?: string;
  FIREBASE_SERVICE_ACCOUNT_JSON?: string;
  GOOGLE_SERVICE_ACCOUNT_JSON?: string;
  FIREBASE_CLIENT_EMAIL?: string;
  FIREBASE_PRIVATE_KEY?: string;
}

export interface RecipientAuthContext {
  userId: string;
  role: 'ADMIN' | 'REGISTRATION_OFFICER' | 'COACH' | 'STUDENT';
  studentId?: string;
  displayName?: string;
  email?: string;
}

export interface FirestoreQueryExecutor {
  getDocument(collectionPath: string, docId: string): Promise<Record<string, unknown> | null>;
  queryCollection(
    collectionId: string,
    filters: Array<{ field: string; op: 'EQUAL' | 'IN'; value: unknown }>,
    limit?: number
  ): Promise<Array<{ id: string; data: Record<string, unknown> }>>;
  createDocument(
    collectionId: string,
    docId: string,
    data: Record<string, unknown>
  ): Promise<void>;
  updateDocument?(
    collectionId: string,
    docId: string,
    data: Record<string, unknown>
  ): Promise<void>;
}

const STUDENT_ID_PATTERN = /^[A-Za-z0-9_-]{3,24}$/;

const jsonResponse = (payload: unknown, status = 200) =>
  new Response(JSON.stringify(payload), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });

export function isValidStudentId(studentId: string): boolean {
  return STUDENT_ID_PATTERN.test(studentId.trim());
}

export function isStudentActive(doc: Record<string, unknown>): boolean {
  if (typeof doc.isActive === 'boolean') return doc.isActive;
  if (typeof doc.active === 'boolean') return doc.active;
  const rawStatus = String(doc.status || doc.membershipStatus || 'active').trim().toLowerCase();
  return !['inactive', 'disabled', 'suspended', 'archived', 'blocked'].includes(rawStatus);
}

/**
 * Resolves a student record from Firestore `students` collection by document ID
 * or by `studentId` / `student_id` field without exposing private PII fields.
 */
export async function findFirestoreStudent(
  firestore: FirestoreQueryExecutor,
  rawStudentId: string
): Promise<{ docId: string; data: Record<string, unknown> } | null> {
  const cleanId = rawStudentId.trim();
  if (!isValidStudentId(cleanId)) return null;

  const direct = await firestore.getDocument('students', cleanId);
  if (direct) {
    return { docId: cleanId, data: direct };
  }

  for (const field of ['studentId', 'student_id']) {
    const matches = await firestore.queryCollection(
      'students',
      [{ field, op: 'EQUAL', value: cleanId }],
      1
    );
    if (matches.length > 0) {
      return { docId: matches[0].id, data: matches[0].data };
    }
    const upper = cleanId.toUpperCase();
    if (upper !== cleanId) {
      const upperMatches = await firestore.queryCollection(
        'students',
        [{ field, op: 'EQUAL', value: upper }],
        1
      );
      if (upperMatches.length > 0) {
        return { docId: upperMatches[0].id, data: upperMatches[0].data };
      }
    }
  }

  return null;
}

async function resolveFeeSettingsFromFirestore(
  firestore: FirestoreQueryExecutor,
  studentDoc: Record<string, unknown>
): Promise<{ monthlyFee: number; currency: string }> {
  const studentCustomFee = Number(
    studentDoc.monthlyFee ?? studentDoc.monthly_fee ?? studentDoc.feeAmount ?? 0
  );
  if (Number.isFinite(studentCustomFee) && studentCustomFee > 0) {
    return {
      monthlyFee: studentCustomFee,
      currency: String(studentDoc.currency || 'ETB'),
    };
  }

  const candidateDocs = [
    ['feeSettings', 'current'],
    ['feeSettings', 'default'],
    ['settings', 'fees'],
    ['settings', 'feeSettings'],
    ['academySettings', 'fees'],
  ] as const;

  for (const [col, id] of candidateDocs) {
    const doc = await firestore.getDocument(col, id);
    if (doc) {
      const amount = Number(
        doc.currentMonthlyFee ?? doc.monthlyFee ?? doc.currentFee ?? doc.amount ?? 0
      );
      if (Number.isFinite(amount) && amount > 0) {
        return {
          monthlyFee: amount,
          currency: String(doc.currency || 'ETB'),
        };
      }
    }
  }

  const queried = await firestore.queryCollection('feeSettings', [], 1);
  if (queried.length > 0) {
    const d = queried[0].data;
    const amount = Number(d.currentMonthlyFee ?? d.monthlyFee ?? d.currentFee ?? d.amount ?? 0);
    if (Number.isFinite(amount) && amount > 0) {
      return { monthlyFee: amount, currency: String(d.currency || 'ETB') };
    }
  }

  return { monthlyFee: 0, currency: 'ETB' };
}

async function listPaymentAccountsFromFirestore(
  firestore: FirestoreQueryExecutor
): Promise<Array<{
  id: string;
  bankName: string;
  accountNumber: string;
  accountHolder: string;
  isActive: boolean;
  updatedAt: string;
  updatedBy: string;
}>> {
  const docs = await firestore.queryCollection('paymentAccounts', [], 50);
  if (docs.length > 0) {
    return docs.map((entry) => {
      const d = entry.data;
      const statusRaw = String(d.status || '').trim().toLowerCase();
      const isActive =
        typeof d.isActive === 'boolean'
          ? d.isActive
          : typeof d.active === 'boolean'
          ? d.active
          : statusRaw !== 'inactive' && statusRaw !== 'disabled';
      return {
        id: String(d.id || entry.id),
        bankName: String(d.bankName || d.bank_name || '').trim(),
        accountNumber: String(d.accountNumber || d.bankAccountNumber || d.account_number || '').trim(),
        accountHolder: String(d.accountHolder || d.bankAccountHolder || d.accountName || '').trim(),
        isActive,
        updatedAt: String(d.updatedAt || d.createdAt || ''),
        updatedBy: String(d.updatedBy || d.updatedByEmail || ''),
      };
    });
  }
  return [];
}

async function resolveBankSettingsFromFirestore(
  firestore: FirestoreQueryExecutor
): Promise<{
  bankName: string;
  bankAccountNumber: string;
  bankAccountHolder: string;
  currentFee: number;
  currency: string;
  activeAccounts: Array<{
    id: string;
    bankName: string;
    accountNumber: string;
    accountHolder: string;
    isActive: boolean;
    updatedAt: string;
    updatedBy: string;
  }>;
}> {
  const configuredAccounts = await listPaymentAccountsFromFirestore(firestore);
  const activeAccounts = configuredAccounts.filter(
    (a) => a.isActive && (a.bankName.length > 0 || a.accountNumber.length > 0)
  );

  const candidateDocs = [
    ['bankSettings', 'current'],
    ['settings', 'bank'],
    ['academySettings', 'bank'],
    ['feeSettings', 'current'],
    ['feeSettings', 'default'],
    ['settings', 'fees'],
    ['settings', 'feeSettings'],
    ['academySettings', 'fees'],
  ] as const;

  let bankName = activeAccounts[0]?.bankName || '';
  let bankAccountNumber = activeAccounts[0]?.accountNumber || '';
  let bankAccountHolder = activeAccounts[0]?.accountHolder || '';
  let currentFee = 0;
  let currency = 'ETB';

  const absorb = (doc: Record<string, unknown> | null) => {
    if (!doc) return;
    if (configuredAccounts.length === 0) {
      if (!bankName) {
        bankName = String(doc.bankName || doc.bank_name || doc.academyBankName || '').trim();
      }
      if (!bankAccountNumber) {
        bankAccountNumber = String(
          doc.bankAccountNumber || doc.bank_account_number || doc.accountNumber || doc.account_number || ''
        ).trim();
      }
      if (!bankAccountHolder) {
        bankAccountHolder = String(
          doc.bankAccountHolder || doc.bank_account_holder || doc.accountHolder || doc.accountName || ''
        ).trim();
      }
    }
    if (currentFee <= 0) {
      const amount = Number(doc.currentMonthlyFee ?? doc.monthlyFee ?? doc.currentFee ?? doc.amount ?? 0);
      if (Number.isFinite(amount) && amount > 0) {
        currentFee = amount;
      }
    }
    if (doc.currency) {
      currency = String(doc.currency);
    }
  };

  for (const [col, id] of candidateDocs) {
    absorb(await firestore.getDocument(col, id));
    if (bankName && bankAccountNumber && currentFee > 0) break;
  }

  if ((!bankName || !bankAccountNumber) && configuredAccounts.length === 0) {
    for (const col of ['bankSettings', 'feeSettings']) {
      const rows = await firestore.queryCollection(col, [], 1);
      if (rows.length > 0) absorb(rows[0].data);
    }
  }

  const resolvedActiveList =
    configuredAccounts.length > 0
      ? activeAccounts
      : bankName || bankAccountNumber
      ? [
          {
            id: 'default',
            bankName,
            accountNumber: bankAccountNumber,
            accountHolder: bankAccountHolder,
            isActive: true,
            updatedAt: '',
            updatedBy: '',
          },
        ]
      : [];

  return {
    bankName,
    bankAccountNumber,
    bankAccountHolder,
    currentFee,
    currency,
    activeAccounts: resolvedActiveList,
  };
}

const REQUIRED_CBE_ACCOUNT_NUMBER = '100022659078';
const REQUIRED_CBE_ACCOUNT_HOLDER = 'Biruk World Taekwondo Academy';

function isRequiredCbeDestination(settings: Awaited<ReturnType<typeof resolveBankSettingsFromFirestore>>): boolean {
  return settings.activeAccounts.some((account) => {
    const bank = account.bankName.trim().toLowerCase();
    return account.isActive &&
      (bank === 'cbe' || bank.includes('commercial bank of ethiopia')) &&
      account.accountNumber.replace(/\\s+/g, '') === REQUIRED_CBE_ACCOUNT_NUMBER &&
      account.accountHolder.trim().toLowerCase() === REQUIRED_CBE_ACCOUNT_HOLDER.toLowerCase();
  });
}

async function findActivePeriodSubmission(
  firestore: FirestoreQueryExecutor,
  studentId: string,
  ethMonth: number,
  ethYear: number
): Promise<{ status: string; bankReference: string } | null> {
  for (const collectionName of ['paymentSubmissions', 'payment_submissions']) {
    for (const idField of ['beneficiaryStudentId', 'studentId']) {
      const rows = await firestore.queryCollection(
        collectionName,
        [
          { field: idField, op: 'EQUAL', value: studentId },
          { field: 'ethiopianMonth', op: 'EQUAL', value: ethMonth },
          { field: 'ethiopianYear', op: 'EQUAL', value: ethYear },
        ],
        10
      );
      const active = rows.find((r) => {
        const st = String(r.data.status || '').toLowerCase();
        return st === 'approved' || st === 'paid' || st === 'pending';
      });
      if (active) {
        return {
          status: String(active.data.status || 'pending').toLowerCase(),
          bankReference: String(
            active.data.bankReference || active.data.referenceNumber || ''
          ),
        };
      }
    }
  }
  return null;
}

export async function handleFirestorePaymentRecipientRoutes(
  request: Request,
  auth: RecipientAuthContext | null,
  url: URL,
  firestore: FirestoreQueryExecutor
): Promise<Response | null> {
  const path = url.pathname;
  const method = request.method.toUpperCase();

  // 0. Student Bank Settings (authenticated students & staff - active accounts only)
  if (method === 'GET' && path === '/student/bank-settings') {
    if (!auth) {
      return jsonResponse({ success: false, error: 'Authentication token required' }, 401);
    }
    const settings = await resolveBankSettingsFromFirestore(firestore);
    const cbeConfigured = isRequiredCbeDestination(settings);
    return jsonResponse({
      success: true,
      paymentConfigurationValid: cbeConfigured,
      paymentConfigurationMessage: cbeConfigured ? '' : 'Academy CBE payment details are not configured correctly. Please contact the academy.',
      currentMonthlyFee: settings.currentFee,
      currentFee: settings.currentFee,
      currency: settings.currency,
      bankName: cbeConfigured ? 'Commercial Bank of Ethiopia (CBE)' : '',
      bankAccountNumber: cbeConfigured ? REQUIRED_CBE_ACCOUNT_NUMBER : '',
      bankAccountHolder: cbeConfigured ? REQUIRED_CBE_ACCOUNT_HOLDER : '',
      accounts: cbeConfigured ? settings.activeAccounts.filter((a) => a.accountNumber.replace(/\\s+/g, '') === REQUIRED_CBE_ACCOUNT_NUMBER) : [],
      activeAccounts: cbeConfigured ? settings.activeAccounts.filter((a) => a.accountNumber.replace(/\\s+/g, '') === REQUIRED_CBE_ACCOUNT_NUMBER) : [],
    });
  }

  // 0b. Admin Payment Accounts Management (ADMIN only -> paymentAccounts collection)
  if (path === '/admin/payment-accounts' || path.startsWith('/admin/payment-accounts/')) {
    if (!auth) {
      return jsonResponse({ success: false, error: 'Authentication token required' }, 401);
    }
    if (auth.role !== 'ADMIN') {
      return jsonResponse({ success: false, error: 'Administrator access required.' }, 403);
    }

    if (method === 'GET' && path === '/admin/payment-accounts') {
      const configured = await listPaymentAccountsFromFirestore(firestore);
      if (configured.length > 0) {
        return jsonResponse({ success: true, accounts: configured });
      }
      const fallback = await resolveBankSettingsFromFirestore(firestore);
      return jsonResponse({ success: true, accounts: fallback.activeAccounts });
    }

    if (method === 'POST' && path === '/admin/payment-accounts') {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body) {
        return jsonResponse({ success: false, error: 'Invalid bank account payload.' }, 400);
      }
      const bankName = String(body.bankName || body.bank_name || '').trim();
      const accountNumber = String(body.accountNumber || body.bankAccountNumber || '').trim();
      const accountHolder = String(body.accountHolder || body.bankAccountHolder || '').trim();
      const isActive = body.isActive !== false && body.active !== false && String(body.status || '').toLowerCase() !== 'inactive';
      if (bankName.length < 2 || accountNumber.length < 5) {
        return jsonResponse({ success: false, error: 'Valid bank name and account number are required.' }, 400);
      }
      const accountId = crypto.randomUUID();
      const nowIso = new Date().toISOString();
      const docData = {
        id: accountId,
        bankName,
        accountNumber,
        bankAccountNumber: accountNumber,
        accountHolder,
        bankAccountHolder: accountHolder,
        isActive,
        status: isActive ? 'active' : 'inactive',
        updatedAt: nowIso,
        updatedBy: auth.email || auth.userId,
      };
      await firestore.createDocument('paymentAccounts', accountId, docData);
      if (isActive && firestore.updateDocument) {
        await firestore.updateDocument('bankSettings', 'current', docData).catch(() => {});
      }
      return jsonResponse({ success: true, account: docData }, 201);
    }

    const patchMatch = path.match(/^\/admin\/payment-accounts\/([^/]+)$/);
    if ((method === 'PATCH' || method === 'PUT') && patchMatch) {
      const accountId = decodeURIComponent(patchMatch[1]);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      if (!body) {
        return jsonResponse({ success: false, error: 'Invalid bank account update payload.' }, 400);
      }
      const existing = await firestore.getDocument('paymentAccounts', accountId);
      const bankName = String(body.bankName || body.bank_name || existing?.bankName || '').trim();
      const accountNumber = String(
        body.accountNumber || body.bankAccountNumber || existing?.accountNumber || existing?.bankAccountNumber || ''
      ).trim();
      const accountHolder = String(
        body.accountHolder || body.bankAccountHolder || existing?.accountHolder || existing?.bankAccountHolder || ''
      ).trim();
      const isActive =
        typeof body.isActive === 'boolean'
          ? body.isActive
          : typeof body.active === 'boolean'
          ? body.active
          : body.status !== undefined
          ? String(body.status).toLowerCase() !== 'inactive'
          : existing?.isActive !== false;

      if (bankName.length < 2 || accountNumber.length < 5) {
        return jsonResponse({ success: false, error: 'Valid bank name and account number are required.' }, 400);
      }
      const nowIso = new Date().toISOString();
      const updatedDoc = {
        id: accountId,
        bankName,
        accountNumber,
        bankAccountNumber: accountNumber,
        accountHolder,
        bankAccountHolder: accountHolder,
        isActive,
        status: isActive ? 'active' : 'inactive',
        updatedAt: nowIso,
        updatedBy: auth.email || auth.userId,
      };
      if (existing && firestore.updateDocument) {
        await firestore.updateDocument('paymentAccounts', accountId, updatedDoc);
      } else {
        await firestore.createDocument('paymentAccounts', accountId, updatedDoc);
      }
      return jsonResponse({ success: true, account: updatedDoc }, 200);
    }
  }

  // 1. Dedicated Payment Recipient Lookup (authenticated students & staff)
  if (
    method === 'GET' &&
    (path === '/student/payment-recipient' || path === '/student/beneficiary-lookup')
  ) {
    if (!auth) {
      return jsonResponse({ success: false, error: 'Authentication token required' }, 401);
    }

    const rawId = (url.searchParams.get('studentId') || url.searchParams.get('id') || '').trim();
    if (!rawId) {
      return jsonResponse({ success: false, error: 'Enter a Student ID to verify.' }, 400);
    }
    if (!isValidStudentId(rawId)) {
      return jsonResponse(
        { success: false, error: 'Invalid Student ID format. Use 3–24 letters, numbers, "-" or "_".' },
        400
      );
    }

    const found = await findFirestoreStudent(firestore, rawId);
    if (!found) {
      return jsonResponse({ success: false, error: `No student found with ID ${rawId}.` }, 404);
    }

    const student = found.data;
    const studentId = String(student.studentId || student.student_id || found.docId);
    const fullName = String(student.fullName || student.full_name || student.name || '').trim();
    const belt = String(student.belt || student.beltLevel || 'White Belt');
    const active = isStudentActive(student);

    if (!active) {
      const inactiveMsg = `Student ${fullName || studentId} (${studentId}) is inactive and cannot receive fee payments.`;
      return jsonResponse(
        {
          success: false,
          code: 'INACTIVE_STUDENT',
          error: inactiveMsg,
          recipient: {
            studentId,
            fullName: fullName || studentId,
            belt,
            status: 'inactive',
            isActive: false,
            eligibleForPayment: false,
            lockReason: inactiveMsg,
          },
        },
        422
      );
    }

    const feeInfo = await resolveFeeSettingsFromFirestore(firestore, student);
    const ethMonth = Number(url.searchParams.get('ethiopianMonth')) || currentEthiopianDateFallback().month;
    const ethYear = Number(url.searchParams.get('ethiopianYear')) || currentEthiopianDateFallback().year;
    const periodLabel = `${ethMonthName(ethMonth)} ${ethYear} E.C.`;

    const existing = await findActivePeriodSubmission(firestore, studentId, ethMonth, ethYear);
    const billingStatus = existing
      ? existing.status === 'approved' || existing.status === 'paid'
        ? 'PAID'
        : 'PENDING'
      : 'UNPAID';
    const eligibleForPayment = billingStatus === 'UNPAID';
    const lockReason =
      billingStatus === 'PAID'
        ? `${fullName || studentId} has already PAID for ${periodLabel}.`
        : billingStatus === 'PENDING'
        ? `${fullName || studentId} already has a PENDING payment receipt for ${periodLabel}.`
        : '';

    const maskedRecipient = {
      studentId,
      fullName: fullName || studentId,
      belt,
      status: 'active',
      isActive: true,
      currentBillingPeriod: periodLabel,
      ethiopianMonth: ethMonth,
      ethiopianYear: ethYear,
      monthlyFee: feeInfo.monthlyFee,
      currency: feeInfo.currency,
      billingStatus,
      eligibleForPayment,
      lockReason,
      existingSubmissionSummary: existing?.bankReference
        ? `Ref ${existing.bankReference} (${existing.status.toUpperCase()})`
        : '',
    };

    return jsonResponse({
      success: true,
      recipient: maskedRecipient,
      beneficiary: maskedRecipient,
    });
  }

  // 1b. Server-authoritative 30-minute student payment attempt.
  if (method === 'POST' && path === '/student/payment-attempts') {
    if (!auth || auth.role !== 'STUDENT' || !auth.studentId) {
      return jsonResponse({ success: false, error: 'Student account required.' }, 403);
    }
    const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
    if (!body) return jsonResponse({ success: false, error: 'Invalid payment attempt payload.' }, 400);
    const beneficiaryId = String(body.beneficiaryStudentId || auth.studentId).trim();
    const ethMonth = Number(body.ethiopianMonth);
    const ethYear = Number(body.ethiopianYear);
    if (!isValidStudentId(beneficiaryId) || !Number.isInteger(ethMonth) || ethMonth < 1 || ethMonth > 13 ||
        !Number.isInteger(ethYear) || ethYear < 2010) {
      return jsonResponse({ success: false, error: 'Valid beneficiary and Ethiopian billing period are required.' }, 400);
    }
    const beneficiary = await findFirestoreStudent(firestore, beneficiaryId);
    if (!beneficiary) return jsonResponse({ success: false, error: 'Beneficiary student was not found.' }, 404);
    if (!isStudentActive(beneficiary.data)) {
      return jsonResponse({ success: false, code: 'INACTIVE_STUDENT', error: 'Inactive students cannot receive fee payments.' }, 422);
    }
    const resolvedId = String(beneficiary.data.studentId || beneficiary.data.student_id || beneficiary.docId);
    const existing = await findActivePeriodSubmission(firestore, resolvedId, ethMonth, ethYear);
    if (existing) {
      const status = existing.status === 'approved' || existing.status === 'paid' ? 'PAID' : 'PENDING';
      return jsonResponse({ success: false, code: 'DUPLICATE_PERIOD_PAYMENT',
        error: status === 'PAID' ? 'This billing period is already paid.' : 'A payment receipt is already awaiting verification.' }, 409);
    }
    const bankSettings = await resolveBankSettingsFromFirestore(firestore);
    if (!isRequiredCbeDestination(bankSettings)) {
      return jsonResponse({ success: false, code: 'CBE_PAYMENT_CONFIGURATION_INVALID',
        error: 'Academy CBE payment details are not configured correctly. No payment attempt was created.' }, 503);
    }
    const now = Date.now();
    const attemptId = crypto.randomUUID();
    const createdAt = new Date(now).toISOString();
    const expiresAt = new Date(now + 30 * 60 * 1000).toISOString();
    const fee = await resolveFeeSettingsFromFirestore(firestore, beneficiary.data);
    const attempt = {
      id: attemptId, attemptId, payerStudentId: auth.studentId.trim(),
      beneficiaryStudentId: resolvedId, ethiopianMonth: ethMonth, ethiopianYear: ethYear,
      amount: fee.monthlyFee, currency: fee.currency, status: 'open',
      paymentProvider: 'CBE', paymentAccountNumber: REQUIRED_CBE_ACCOUNT_NUMBER,
      paymentAccountName: REQUIRED_CBE_ACCOUNT_HOLDER,
      createdAt, expiresAt, createdAtEpochMs: now, expiresAtEpochMs: now + 30 * 60 * 1000,
    };
    await firestore.createDocument('paymentAttempts', attemptId, attempt);
    return jsonResponse({ success: true, attempt }, 201);
  }

  // 2. Payment Evidence Submission (self or third-party recipient)
  if (method === 'POST' && (path === '/student/payment-evidence' || path === '/student/payment-evidence-v2')) {
    if (!auth) {
      return jsonResponse({ success: false, error: 'Authentication token required' }, 401);
    }
    if (auth.role !== 'STUDENT' || !auth.studentId) {
      return jsonResponse({ success: false, error: 'Student account required.' }, 403);
    }

    const body = await parsePaymentSubmissionPayload(request);
    if (!body) {
      return jsonResponse({ success: false, error: 'Invalid payment submission payload.' }, 400);
    }

    const attemptId = String(body.paymentAttemptId || body.attemptId || '').trim();
    if (!attemptId) return jsonResponse({ success: false, error: 'A valid 30-minute payment attempt is required.', code: 'PAYMENT_ATTEMPT_REQUIRED' }, 400);
    const paymentAttempt = await firestore.getDocument('paymentAttempts', attemptId);
    if (!paymentAttempt || String(paymentAttempt.payerStudentId || '').toLowerCase() !== auth.studentId.toLowerCase()) {
      return jsonResponse({ success: false, error: 'Payment attempt was not found for this student.', code: 'INVALID_PAYMENT_ATTEMPT' }, 403);
    }
    if (String(paymentAttempt.status || '') !== 'open' || Date.now() > Number(paymentAttempt.expiresAtEpochMs || 0)) {
      return jsonResponse({ success: false, error: 'The 30-minute payment window has expired. Start a new payment attempt.', code: 'PAYMENT_ATTEMPT_EXPIRED' }, 410);
    }
    const targetId = String(
      body.beneficiaryStudentId || body.recipientStudentId || auth.studentId
    ).trim();
    if (!isValidStudentId(targetId)) {
      return jsonResponse({ success: false, error: 'Invalid recipient Student ID format.' }, 400);
    }

    const ethMonth = Number(body.ethiopianMonth);
    const ethYear = Number(body.ethiopianYear);
    const bankReference = String(body.bankReference || body.referenceNumber || '').trim();
    const notes = String(body.notes || '').trim();

    if (!Number.isInteger(ethMonth) || ethMonth < 1 || ethMonth > 13 || !Number.isInteger(ethYear) || ethYear < 2010) {
      return jsonResponse({ success: false, error: 'Invalid Ethiopian billing period.' }, 400);
    }
    if (bankReference.length < 3) {
      return jsonResponse({ success: false, error: 'Valid bank or transfer reference is required.' }, 400);
    }

    const foundRecipient = await findFirestoreStudent(firestore, targetId);
    if (!foundRecipient) {
      return jsonResponse({ success: false, error: `No student found with ID ${targetId}.` }, 404);
    }

    const recipientData = foundRecipient.data;
    const recipientId = String(
      recipientData.studentId || recipientData.student_id || foundRecipient.docId
    );
    const recipientName = String(
      recipientData.fullName || recipientData.full_name || recipientData.name || recipientId
    ).trim();

    if (!isStudentActive(recipientData)) {
      return jsonResponse(
        {
          success: false,
          code: 'INACTIVE_STUDENT',
          error: `Student ${recipientName} (${recipientId}) is inactive and cannot receive fee payments.`,
        },
        422
      );
    }

    if (
      String(paymentAttempt.beneficiaryStudentId || '').toLowerCase() !== recipientId.toLowerCase() ||
      Number(paymentAttempt.ethiopianMonth) !== ethMonth ||
      Number(paymentAttempt.ethiopianYear) !== ethYear
    ) {
      return jsonResponse({ success: false, error: 'Payment attempt does not match the selected beneficiary or billing period.', code: 'PAYMENT_ATTEMPT_MISMATCH' }, 409);
    }
    const periodLabel = `${ethMonthName(ethMonth)} ${ethYear} E.C.`;
    const activeExisting = await findActivePeriodSubmission(firestore, recipientId, ethMonth, ethYear);
    if (activeExisting) {
      const reason =
        activeExisting.status === 'approved' || activeExisting.status === 'paid'
          ? `Fee for ${periodLabel} is already PAID for ${recipientName}.`
          : `A PENDING verification receipt already exists for ${recipientName} in ${periodLabel}.`;
      return jsonResponse({ success: false, code: 'DUPLICATE_PERIOD_PAYMENT', error: reason }, 409);
    }

    const payerStudentId = auth.studentId.trim();
    const foundPayer = await findFirestoreStudent(firestore, payerStudentId);
    const payerName = String(
      foundPayer?.data.fullName ||
        foundPayer?.data.full_name ||
        auth.displayName ||
        payerStudentId
    ).trim();

    const feeInfo = await resolveFeeSettingsFromFirestore(firestore, recipientData);
    const clientAmount = Number(body.amount);
    const authoritativeAmount =
      feeInfo.monthlyFee > 0
        ? feeInfo.monthlyFee
        : Number.isFinite(clientAmount) && clientAmount > 0
        ? clientAmount
        : 0;

    const isThirdParty = recipientId.toLowerCase() !== payerStudentId.toLowerCase();
    const submissionId = attemptId;
    const nowIso = new Date().toISOString();

    const docData = {
      id: submissionId,
      submissionId,
      paymentAttemptId: attemptId,
      studentId: recipientId,
      studentName: recipientName,
      payerStudentId,
      payerName,
      beneficiaryStudentId: recipientId,
      beneficiaryName: recipientName,
      isThirdPartyPayment: isThirdParty,
      amount: authoritativeAmount,
      currency: feeInfo.currency,
      bankReference,
      ethiopianMonth: ethMonth,
      ethiopianMonthName: ethMonthName(ethMonth),
      ethiopianYear: ethYear,
      billingPeriodLabel: periodLabel,
      status: 'pending',
      notes,
      submittedAt: nowIso,
    };

    try {
      // Reusing the attempt ID as the submission document ID makes retries idempotent:
      // Firestore will reject a second create for the same attempt.
      await firestore.createDocument('paymentSubmissions', submissionId, docData);
    } catch (error) {
      const alreadySubmitted = await firestore.getDocument('paymentSubmissions', submissionId);
      if (alreadySubmitted) {
        return jsonResponse({ success: true, submission: alreadySubmitted, duplicateRetry: true }, 200);
      }
      throw error;
    }
    if (firestore.updateDocument) {
      await firestore.updateDocument('paymentAttempts', attemptId, { ...paymentAttempt, status: 'submitted', submissionId, submittedAt: nowIso });
    }

    return jsonResponse({ success: true, submission: docData }, 201);
  }

  return null;
}

async function parsePaymentSubmissionPayload(
  request: Request
): Promise<Record<string, unknown> | null> {
  const ct = (request.headers.get('content-type') || '').toLowerCase();
  if (ct.includes('multipart/form-data')) {
    const form = await request.formData().catch(() => null);
    if (!form) return null;
    const obj: Record<string, unknown> = {};
    for (const [k, v] of form.entries()) {
      if (typeof v === 'string') obj[k] = v;
    }
    return obj;
  }
  return (await request.json().catch(() => null)) as Record<string, unknown> | null;
}

/**
 * Firestore REST API client for Cloudflare Workers using Google Service Account credentials.
 */
export function createFirestoreRestClient(env: FirestoreWorkerEnv): FirestoreQueryExecutor | null {
  const sa = parseServiceAccount(env);
  const projectId = env.FIREBASE_PROJECT_ID || sa?.project_id;
  if (!projectId || !sa) return null;

  const baseUrl = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents`;
  let cachedToken: { accessToken: string; expiresAtMs: number } | null = null;

  async function getAccessToken(): Promise<string> {
    if (cachedToken && Date.now() < cachedToken.expiresAtMs - 60_000) {
      return cachedToken.accessToken;
    }
    const nowSec = Math.floor(Date.now() / 1000);
    const header = base64UrlEncodeJson({ alg: 'RS256', typ: 'JWT' });
    const claims = base64UrlEncodeJson({
      iss: sa!.client_email,
      scope: 'https://www.googleapis.com/auth/datastore',
      aud: 'https://oauth2.googleapis.com/token',
      iat: nowSec,
      exp: nowSec + 3600,
    });
    const signingInput = `${header}.${claims}`;
    const key = await importPkcs8PrivateKey(sa!.private_key);
    const sig = await crypto.subtle.sign(
      'RSASSA-PKCS1-v1_5',
      key,
      new TextEncoder().encode(signingInput)
    );
    const assertion = `${signingInput}.${base64UrlEncodeBytes(new Uint8Array(sig))}`;

    const tokenRes = await fetch('https://oauth2.googleapis.com/token', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${encodeURIComponent(assertion)}`,
    });
    if (!tokenRes.ok) {
      throw new Error(`Service account token exchange failed (${tokenRes.status})`);
    }
    const tokenJson = (await tokenRes.json()) as { access_token: string; expires_in?: number };
    cachedToken = {
      accessToken: tokenJson.access_token,
      expiresAtMs: Date.now() + (tokenJson.expires_in || 3600) * 1000,
    };
    return cachedToken.accessToken;
  }

  return {
    async getDocument(collectionPath, docId) {
      const token = await getAccessToken();
      const res = await fetch(`${baseUrl}/${collectionPath}/${encodeURIComponent(docId)}`, {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (res.status === 404) return null;
      if (!res.ok) throw new Error(`Firestore GET failed (${res.status})`);
      const json = (await res.json()) as { fields?: Record<string, FirestoreValue> };
      return json.fields ? decodeFirestoreFields(json.fields) : null;
    },

    async queryCollection(collectionId, filters, limit = 10) {
      const token = await getAccessToken();
      const structuredQuery: Record<string, unknown> = {
        from: [{ collectionId }],
        limit,
      };
      if (filters.length === 1) {
        structuredQuery.where = {
          fieldFilter: {
            field: { fieldPath: filters[0].field },
            op: filters[0].op === 'IN' ? 'IN' : 'EQUAL',
            value: encodeFirestoreValue(filters[0].value),
          },
        };
      } else if (filters.length > 1) {
        structuredQuery.where = {
          compositeFilter: {
            op: 'AND',
            filters: filters.map((f) => ({
              fieldFilter: {
                field: { fieldPath: f.field },
                op: f.op === 'IN' ? 'IN' : 'EQUAL',
                value: encodeFirestoreValue(f.value),
              },
            })),
          },
        };
      }

      const res = await fetch(`${baseUrl}:runQuery`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ structuredQuery }),
      });
      if (!res.ok) throw new Error(`Firestore runQuery failed (${res.status})`);
      const rows = (await res.json()) as Array<{
        document?: { name: string; fields?: Record<string, FirestoreValue> };
      }>;
      return rows
        .filter((r) => !!r.document?.fields)
        .map((r) => {
          const fullName = r.document!.name;
          const id = fullName.substring(fullName.lastIndexOf('/') + 1);
          return { id, data: decodeFirestoreFields(r.document!.fields!) };
        });
    },

    async createDocument(collectionId, docId, data) {
      const token = await getAccessToken();
      const fields: Record<string, FirestoreValue> = {};
      for (const [k, v] of Object.entries(data)) {
        if (v !== undefined) fields[k] = encodeFirestoreValue(v);
      }
      const res = await fetch(`${baseUrl}/${collectionId}?documentId=${encodeURIComponent(docId)}`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ fields }),
      });
      if (!res.ok) throw new Error(`Firestore create failed (${res.status})`);
    },

    async updateDocument(collectionId, docId, data) {
      const token = await getAccessToken();
      const fields: Record<string, FirestoreValue> = {};
      for (const [k, v] of Object.entries(data)) {
        if (v !== undefined) fields[k] = encodeFirestoreValue(v);
      }
      const res = await fetch(`${baseUrl}/${collectionId}/${encodeURIComponent(docId)}`, {
        method: 'PATCH',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ fields }),
      });
      if (!res.ok) throw new Error(`Firestore patch failed (${res.status})`);
    },
  };
}

type FirestoreValue =
  | { stringValue: string }
  | { integerValue: string }
  | { doubleValue: number }
  | { booleanValue: boolean }
  | { nullValue: null }
  | { mapValue: { fields: Record<string, FirestoreValue> } }
  | { arrayValue: { values?: FirestoreValue[] } };

function decodeFirestoreFields(fields: Record<string, FirestoreValue>): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(fields)) {
    out[k] = decodeFirestoreValue(v);
  }
  return out;
}

function decodeFirestoreValue(v: FirestoreValue): unknown {
  if ('stringValue' in v) return v.stringValue;
  if ('integerValue' in v) return Number(v.integerValue);
  if ('doubleValue' in v) return v.doubleValue;
  if ('booleanValue' in v) return v.booleanValue;
  if ('nullValue' in v) return null;
  if ('mapValue' in v) return decodeFirestoreFields(v.mapValue.fields || {});
  if ('arrayValue' in v) return (v.arrayValue.values || []).map(decodeFirestoreValue);
  return null;
}

function encodeFirestoreValue(v: unknown): FirestoreValue {
  if (v === null || v === undefined) return { nullValue: null };
  if (typeof v === 'boolean') return { booleanValue: v };
  if (typeof v === 'number') {
    return Number.isInteger(v) ? { integerValue: String(v) } : { doubleValue: v };
  }
  if (Array.isArray(v)) {
    return { arrayValue: { values: v.map(encodeFirestoreValue) } };
  }
  if (typeof v === 'object') {
    const fields: Record<string, FirestoreValue> = {};
    for (const [k, val] of Object.entries(v as Record<string, unknown>)) {
      fields[k] = encodeFirestoreValue(val);
    }
    return { mapValue: { fields } };
  }
  return { stringValue: String(v) };
}

function parseServiceAccount(
  env: FirestoreWorkerEnv
): { project_id?: string; client_email: string; private_key: string } | null {
  const raw = env.FIREBASE_SERVICE_ACCOUNT_JSON || env.GOOGLE_SERVICE_ACCOUNT_JSON;
  if (raw) {
    try {
      const parsed = JSON.parse(raw) as {
        project_id?: string;
        client_email?: string;
        private_key?: string;
      };
      if (parsed.client_email && parsed.private_key) {
        return {
          project_id: parsed.project_id,
          client_email: parsed.client_email,
          private_key: parsed.private_key,
        };
      }
    } catch {
      return null;
    }
  }
  if (env.FIREBASE_CLIENT_EMAIL && env.FIREBASE_PRIVATE_KEY) {
    return {
      project_id: env.FIREBASE_PROJECT_ID,
      client_email: env.FIREBASE_CLIENT_EMAIL,
      private_key: env.FIREBASE_PRIVATE_KEY.replace(/\\n/g, '\n'),
    };
  }
  return null;
}

async function importPkcs8PrivateKey(pem: string): Promise<CryptoKey> {
  const clean = pem
    .replace(/-----BEGIN PRIVATE KEY-----/g, '')
    .replace(/-----END PRIVATE KEY-----/g, '')
    .replace(/\s+/g, '');
  const binStr = atob(clean);
  const bytes = new Uint8Array(binStr.length);
  for (let i = 0; i < binStr.length; i++) {
    bytes[i] = binStr.charCodeAt(i);
  }
  return crypto.subtle.importKey(
    'pkcs8',
    bytes.buffer,
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' },
    false,
    ['sign']
  );
}

function base64UrlEncodeJson(obj: unknown): string {
  return base64UrlEncodeBytes(new TextEncoder().encode(JSON.stringify(obj)));
}

function base64UrlEncodeBytes(bytes: Uint8Array): string {
  let str = '';
  for (let i = 0; i < bytes.length; i++) {
    str += String.fromCharCode(bytes[i]);
  }
  return btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function ethMonthName(month: number): string {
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

function currentEthiopianDateFallback(): { month: number; year: number } {
  const now = new Date();
  const year = now.getUTCFullYear() - (now.getUTCMonth() < 8 ? 8 : 7);
  const month = ((now.getUTCMonth() + 4) % 12) + 1;
  return { month, year };
}
