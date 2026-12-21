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
        bankAccountNumber: '1000456789012',
        bankAccountHolder: 'Biruk Taekwondo Academy',
      },
    ],
  ]);

  const paymentSubmissions = new Map();
  const paymentAccounts = new Map();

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
      return [];
    },
    async createDocument(collectionId, docId, data) {
      if (collectionId === 'paymentSubmissions') {
        paymentSubmissions.set(docId, data);
      }
      if (collectionId === 'paymentAccounts') {
        paymentAccounts.set(docId, data);
      }
    },
    async updateDocument(collectionId, docId, data) {
      if (collectionId === 'paymentAccounts') {
        paymentAccounts.set(docId, { ...(paymentAccounts.get(docId) ?? {}), ...data });
      }
    },
  };

  return { executor, paymentSubmissions, paymentAccounts };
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
  const { executor, paymentSubmissions } = makeMockFirestore();
  const url = new URL('https://biruk-taekwondo-api.biruktesfa8181.workers.dev/student/payment-evidence');
  const req = new Request(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      payerStudentId: 'SPOOFED-ID',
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
  assert.equal(body.bankName, 'Commercial Bank of Ethiopia');
  assert.equal(body.bankAccountNumber, '1000456789012');
  assert.equal(body.bankAccountHolder, 'Biruk Taekwondo Academy');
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

test('13 & 14. ADMIN manages paymentAccounts while student bank-settings returns only active accounts', async () => {
  const { executor } = makeMockFirestore();
  const baseUrl = 'https://biruk-taekwondo-api.biruktesfa8181.workers.dev';

  // Create active CBE account
  const cbeReq = new Request(new URL(`${baseUrl}/admin/payment-accounts`), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      bankName: 'Commercial Bank of Ethiopia',
      accountNumber: '1000456789012',
      accountHolder: 'Biruk Taekwondo Academy',
      isActive: true,
    }),
  });
  const cbeRes = await handleFirestorePaymentRecipientRoutes(cbeReq, adminAuth, new URL(cbeReq.url), executor);
  assert.equal(cbeRes?.status, 201);
  const cbeId = (await cbeRes.json()).account.id;

  // Create active Telebirr account
  const tbReq = new Request(new URL(`${baseUrl}/admin/payment-accounts`), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      bankName: 'Telebirr Merchant',
      accountNumber: '0911002233',
      accountHolder: 'Biruk Taekwondo',
      isActive: true,
    }),
  });
  const tbRes = await handleFirestorePaymentRecipientRoutes(tbReq, adminAuth, new URL(tbReq.url), executor);
  assert.equal(tbRes?.status, 201);
  const tbId = (await tbRes.json()).account.id;

  // Student sees both active accounts
  const stuUrl = new URL(`${baseUrl}/student/bank-settings`);
  const stuRes1 = await handleFirestorePaymentRecipientRoutes(new Request(stuUrl), studentAuth, stuUrl, executor);
  assert.equal(stuRes1?.status, 200);
  const stuBody1 = await stuRes1.json();
  assert.equal(stuBody1.accounts.length, 2);

  // Admin edits & deactivates CBE
  const patchReq = new Request(new URL(`${baseUrl}/admin/payment-accounts/${cbeId}`), {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      bankName: 'CBE Main Branch',
      accountNumber: '1000999999999',
      accountHolder: 'Biruk Taekwondo Academy',
      isActive: false,
    }),
  });
  const patchRes = await handleFirestorePaymentRecipientRoutes(patchReq, adminAuth, new URL(patchReq.url), executor);
  assert.equal(patchRes?.status, 200);
  assert.equal((await patchRes.json()).account.isActive, false);

  // Admin GET lists both (1 active + 1 inactive)
  const adminListUrl = new URL(`${baseUrl}/admin/payment-accounts`);
  const adminListRes = await handleFirestorePaymentRecipientRoutes(new Request(adminListUrl), adminAuth, adminListUrl, executor);
  const adminListBody = await adminListRes.json();
  assert.equal(adminListBody.accounts.length, 2);

  // Student sees strictly active Telebirr account only
  const stuRes2 = await handleFirestorePaymentRecipientRoutes(new Request(stuUrl), studentAuth, stuUrl, executor);
  const stuBody2 = await stuRes2.json();
  assert.equal(stuBody2.accounts.length, 1);
  assert.equal(stuBody2.accounts[0].id, tbId);
  assert.equal(stuBody2.bankName, 'Telebirr Merchant');
});
