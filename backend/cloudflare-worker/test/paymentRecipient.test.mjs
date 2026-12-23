import test from 'node:test';
import assert from 'node:assert/strict';
import { handleFirestorePaymentRecipientRoutes } from '../src/paymentRecipientFirestore.ts';

function makeMockFirestore() {
  const students = new Map([
    [
      '10001',
      {
        studentId: '10001',
        fullName: 'Ambesa Girma',
        belt: 'White Belt',
        status: 'active',
        isActive: true,
        phone: '+251911000001',
        email: 'ambesa.private@example.com',
        dateOfBirth: '2006-03-14',
        emergencyContact: 'Girma T.',
        passwordHash: '$2b$10$secret',
      },
    ],
    [
      'doc-bta-102',
      {
        studentId: '10002',
        fullName: 'Dawit Bekele',
        belt: 'Yellow Belt',
        status: 'active',
        isActive: true,
        monthlyFee: 250,
        currency: 'ETB',
        phone: '+251911000002',
      },
    ],
    [
      '10009',
      {
        studentId: '10009',
        fullName: 'Sara Tadesse',
        belt: 'Green Belt',
        status: 'inactive',
        isActive: false,
      },
    ],
  ]);

  const feeSettings = new Map([
    [
      'current',
      {
        currentMonthlyFee: 200,
        currency: 'ETB',
        bankName: 'Commercial Bank of Ethiopia',
        bankAccountNumber: '100022659078',
        bankAccountHolder: 'Biruk World Taekwondo Academy',
      },
    ],
  ]);

  const paymentSubmissions = new Map();
  const paymentAccounts = new Map();
  const paymentAttempts = new Map();

  const executor = {
    async getDocument(collectionPath, docId) {
      if (collectionPath === 'students') {
        return students.get(docId) ?? null;
      }
      if (collectionPath === 'feeSettings') {
        return feeSettings.get(docId) ?? null;
      }
      if (collectionPath === 'paymentAccounts') {
        return paymentAccounts.get(docId) ?? null;
      }
      if (collectionPath === 'paymentAttempts') {
        return paymentAttempts.get(docId) ?? null;
      }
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
      if (collectionId === 'paymentSubmissions') {
        const out = [];
        for (const [id, data] of paymentSubmissions.entries()) {
          const ok = filters.every((f) => data[f.field] === f.value);
          if (ok) out.push({ id, data });
        }
        return out;
      }
      if (collectionId === 'feeSettings') {
        return Array.from(feeSettings.entries()).map(([id, data]) => ({ id, data }));
      }
      if (collectionId === 'paymentAccounts') {
        const out = [];
        for (const [id, data] of paymentAccounts.entries()) {
          const ok = filters.every((f) => data[f.field] === f.value);
          if (ok) out.push({ id, data });
        }
        return out;
      }
      if (collectionId === 'paymentAttempts') {
        const out = [];
        for (const [id, data] of paymentAttempts.entries()) {
          const ok = filters.every((f) => data[f.field] === f.value);
          if (ok) out.push({ id, data });
        }
        return out;
      }
      return [];
    },
    async createDocument(collectionId, docId, data) {
      if (collectionId === 'paymentSubmissions') {
        paymentSubmissions.set(docId, data);
      }
      if (collectionId === 'paymentAccounts') {
        paymentAccounts.set(docId, data);
      }
      if (collectionId === 'paymentAttempts') {
        paymentAttempts.set(docId, data);
      }
    },
    async updateDocument(collectionId, docId, data) {
      if (collectionId === 'paymentAccounts') {
        paymentAccounts.set(docId, { ...(paymentAccounts.get(docId) ?? {}), ...data });
      }
      if (collectionId === 'paymentAttempts') {
        paymentAttempts.set(docId, { ...(paymentAttempts.get(docId) ?? {}), ...data });
      }
      if (collectionId === 'paymentSubmissions') {
        paymentSubmissions.set(docId, { ...(paymentSubmissions.get(docId) ?? {}), ...data });
      }
    },
  };

  return { executor, paymentSubmissions, paymentAccounts, paymentAttempts };
}

const studentAuth = {
  userId: 'uid-payer-20001',
  role: 'STUDENT',
  studentId: '20001',
  displayName: 'Abebe Bikila',
};

test('1. Existing Student ID 10001 returns masked non-PII recipient data', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=10001&ethiopianMonth=3&ethiopianYear=2019');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(res?.status, 200);
  const body = await res.json();
  assert.equal(body.success, true);
  assert.equal(body.recipient.studentId, '10001');
  assert.equal(body.recipient.fullName, 'Ambesa Girma');
  assert.equal(body.recipient.isActive, true);
  assert.equal(body.recipient.monthlyFee, 200);
  // Ensure no private PII or credentials leak
  assert.equal(body.recipient.phone, undefined);
  assert.equal(body.recipient.email, undefined);
  assert.equal(body.recipient.dateOfBirth, undefined);
  assert.equal(body.recipient.emergencyContact, undefined);
  assert.equal(body.recipient.passwordHash, undefined);
});

test('2. Another valid Student ID queried by studentId field resolves custom fee', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=10002&ethiopianMonth=3&ethiopianYear=2019');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(res?.status, 200);
  const body = await res.json();
  assert.equal(body.recipient.studentId, '10002');
  assert.equal(body.recipient.fullName, 'Dawit Bekele');
  assert.equal(body.recipient.monthlyFee, 250);
  assert.equal(body.recipient.eligibleForPayment, true);
});

test('3. Nonexistent Student ID returns 404', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=99999');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(res?.status, 404);
  const body = await res.json();
  assert.match(body.error, /99999/);
});

test('4. Inactive student returns 422 INACTIVE_STUDENT', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=10009');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(res?.status, 422);
  const body = await res.json();
  assert.equal(body.code, 'INACTIVE_STUDENT');
  assert.equal(body.recipient.isActive, false);
});

test('5 & 6. Empty and invalid Student ID formats return 400', async () => {
  const { executor } = makeMockFirestore();
  for (const query of ['', '?studentId=%20%20', '?studentId=12', '?studentId=10001!@']) {
    const url = new URL(`https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient${query}`);
    const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
    assert.equal(res?.status, 400);
  }
});

test('8. Unauthorized request returns 401', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=10001');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), null, url, executor);
  assert.equal(res?.status, 401);
});

test('9 & 10. Pay for another student attributes payment to verified recipient with pending status and blocks duplicates', async () => {
  const { executor, paymentSubmissions, paymentAttempts } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-evidence');
  const attemptUrl = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-attempts');
  const attemptReq = new Request(attemptUrl, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ beneficiaryStudentId: '10001', ethiopianMonth: 3, ethiopianYear: 2019 }) });
  const attemptRes = await handleFirestorePaymentRecipientRoutes(attemptReq, studentAuth, attemptUrl, executor);
  assert.equal(attemptRes?.status, 201);
  const attemptBody = await attemptRes.json();
  assert.equal(attemptBody.attempt.status, 'open');
  assert.equal(attemptBody.attempt.paymentProvider, 'CBE');
  assert.equal(attemptBody.attempt.paymentAccountNumber, '100022659078');
  assert.equal(attemptBody.attempt.paymentAccountName, 'Biruk World Taekwondo Academy');
  assert.equal(attemptBody.attempt.expiresAtEpochMs - attemptBody.attempt.createdAtEpochMs, 30 * 60 * 1000);

  const req = new Request(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      payerStudentId: 'SPOOFED-ID',
      paymentAttemptId: attemptBody.attempt.id,
      beneficiaryStudentId: '10001',
      bankReference: 'FT2019XYZ123',
      ethiopianMonth: 3,
      ethiopianYear: 2019,
      amount: 99999,
    }),
  });

  const res = await handleFirestorePaymentRecipientRoutes(req, studentAuth, url, executor);
  assert.equal(res?.status, 201);
  const body = await res.json();
  assert.equal(body.submission.status, 'pending');
  assert.equal(body.submission.payerStudentId, '20001');
  assert.equal(body.submission.beneficiaryStudentId, '10001');
  assert.equal(body.submission.studentId, '10001');
  assert.equal(body.submission.isThirdPartyPayment, true);
  // Server overrides client amount with authoritative recipient fee
  assert.equal(body.submission.amount, 200);
  assert.equal(paymentSubmissions.size, 1);
  assert.equal(paymentAttempts.get(attemptBody.attempt.id).status, 'submitted');

  // Replaying the same attempt cannot create a second payment record.
  const retryReq = new Request(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ paymentAttemptId: attemptBody.attempt.id, beneficiaryStudentId: '10001', bankReference: 'FT2019XYZ123', ethiopianMonth: 3, ethiopianYear: 2019, amount: 200 }) });
  const retryRes = await handleFirestorePaymentRecipientRoutes(retryReq, studentAuth, url, executor);
  assert.equal(retryRes?.status, 410);

  // Subsequent lookup for 10001 shows PENDING and blocks duplicate 409
  const lookupUrl = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-recipient?studentId=10001&ethiopianMonth=3&ethiopianYear=2019');
  const lookupRes = await handleFirestorePaymentRecipientRoutes(new Request(lookupUrl), studentAuth, lookupUrl, executor);
  const lookupBody = await lookupRes.json();
  assert.equal(lookupBody.recipient.billingStatus, 'PENDING');
  assert.equal(lookupBody.recipient.eligibleForPayment, false);
});

test('11. Authenticated student can fetch academy bank settings and unauthenticated is rejected', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/bank-settings');

  const unauthRes = await handleFirestorePaymentRecipientRoutes(new Request(url), null, url, executor);
  assert.equal(unauthRes?.status, 401);

  const authRes = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(authRes?.status, 200);
  const body = await authRes.json();
  assert.equal(body.bankName, 'Commercial Bank of Ethiopia (CBE)');
  assert.equal(body.bankAccountNumber, '100022659078');
  assert.equal(body.bankAccountHolder, 'Biruk World Taekwondo Academy');
  assert.equal(body.paymentConfigurationValid, true);
  assert.equal(body.currentMonthlyFee, 200);
});

const adminAuth = {
  userId: 'uid-admin-1',
  role: 'ADMIN',
  email: 'admin@biruktaekwondo.org',
  displayName: 'Master Biruk',
};

const coachAuth = {
  userId: 'uid-coach-1',
  role: 'COACH',
  email: 'coach@biruktaekwondo.org',
  displayName: 'Coach Dawit',
};

test('12. Non-ADMIN users are blocked from /admin/payment-accounts (401/403)', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/admin/payment-accounts');

  const unauthRes = await handleFirestorePaymentRecipientRoutes(new Request(url), null, url, executor);
  assert.equal(unauthRes?.status, 401);

  const studentRes = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(studentRes?.status, 403);

  const coachRes = await handleFirestorePaymentRecipientRoutes(new Request(url), coachAuth, url, executor);
  assert.equal(coachRes?.status, 403);
});

test('13. Student bank settings expose only the configured CBE destination', async () => {
  const { executor } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/bank-settings');
  const res = await handleFirestorePaymentRecipientRoutes(new Request(url), studentAuth, url, executor);
  assert.equal(res?.status, 200);
  const body = await res.json();
  assert.equal(body.paymentConfigurationValid, true);
  assert.equal(body.accounts.length, 1);
  assert.equal(body.accounts[0].accountNumber, '100022659078');
  assert.equal(body.accounts[0].accountHolder, 'Biruk World Taekwondo Academy');
});

test('14. Payment attempt is refused when the configured CBE destination is wrong', async () => {
  const { executor } = makeMockFirestore();
  const wrongAccount = {
    bankName: 'Commercial Bank of Ethiopia',
    bankAccountNumber: '999999999999',
    bankAccountHolder: 'Wrong Account',
    currentMonthlyFee: 200,
    currency: 'ETB',
  };
  executor.getDocument = async (collectionPath, docId) => {
    if (collectionPath === 'feeSettings' && docId === 'current') return wrongAccount;
    return null;
  };
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-attempts');
  const req = new Request(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ beneficiaryStudentId: '10001', ethiopianMonth: 4, ethiopianYear: 2019 }) });
  const res = await handleFirestorePaymentRecipientRoutes(req, studentAuth, url, executor);
  assert.equal(res?.status, 503);
  assert.equal((await res.json()).code, 'CBE_PAYMENT_CONFIGURATION_INVALID');
});
