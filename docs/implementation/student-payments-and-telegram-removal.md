# Student Payments and Telegram Removal — Implementation Specification

## Scope
This change is isolated on `feature/student-payment-window-remove-telegram`. Production/default branch remains unchanged until implementation is tested and reviewed.

## Confirmed payment destination
- Payment method: Commercial Bank of Ethiopia (CBE) only
- Account number: 100022659078
- Account name: Biruk World Taekwondo Academy
- Currency: ETB

The app must retrieve the active payment destination from the server-side academy payment settings. Do not hard-code account details into Android source code or create a duplicate active account if an account record already exists.

## Student payment experience
1. Student selects the fee period and confirms the amount/beneficiary.
2. App requests a payment attempt from the authenticated backend.
3. Backend creates a unique attempt ID and authoritative `createdAt` / `expiresAt` timestamps, with expiry exactly 30 minutes after creation.
4. App displays a payment instruction dialog with the CBE account name, account number, amount, billing period, and remaining time. Include a copy-account-number action.
5. Student enters the transfer reference and optionally attaches a receipt image before expiry.
6. Backend validates the attempt ID, authenticated payer, beneficiary, billing period, and server time. Expired, unknown, mismatched, or already-used attempts are rejected.
7. Accepted evidence is persisted before returning success, with status `PENDING`. The API must never mark a payment `PAID` merely because evidence was submitted.
8. Only an authorized payment reviewer may approve or reject it. Approval records reviewer and review timestamp; rejection records reason.
9. A retry after a network timeout must not create duplicate submissions. The app should refresh payment history and reconcile by attempt/submission ID.

## Persistence and integrity
- Persist payment attempts and submissions server-side; do not rely on Android memory or local countdown state.
- Use unique attempt IDs and idempotent submission handling.
- Preserve the existing active-period duplicate-payment protection.
- Do not delete or overwrite existing payment submissions or receipts during this upgrade.
- Store expiry timestamps in UTC ISO-8601 and compare against server time.
- Keep existing admin review/audit history intact.

## Telegram removal and student photos
- Remove Telegram bot pairing/photo instructions and webhook-driven photo ingestion from the student workflow.
- Preserve existing photo records, URLs, and authenticated photo retrieval.
- Keep the current admin photo upload/replace/delete capability.
- Provide an authenticated Android-native student photo upload path before disabling any Telegram photo workflow that students currently depend on.
- Do not delete Telegram-related student metadata or stored images as part of this change.
- Remove bot secrets/webhook configuration only after the app and backend no longer require them; do not expose or log secrets.

## Required verification before merge/deployment
- New payment attempt expires at 30 minutes according to backend time.
- Attempt cannot be submitted after expiry, including when device clock is changed.
- Attempt cannot be reused for another payer, beneficiary, or billing period.
- Evidence survives app restart and is visible in admin payment review.
- Network retry does not create duplicate payment records.
- Submission status remains `PENDING` until an authorized reviewer approves it.
- Admin approval and rejection preserve reviewer, timestamp, and rejection reason.
- Existing student payment history and receipt files remain readable.
- Student photo retrieval and admin photo management still work after Telegram webhook removal.
- Android build and Cloudflare Worker tests pass.

## Current implementation status
- Repository and existing payment/photo routes inspected.
- Feature branch created.
- No production deployment or data migration performed.
- This document is a specification, not a claim that the feature is implemented.

## Code audit findings (23 December 2026)

### Android
- The current payment proof dialog already uses Android's native photo picker (ActivityResultContracts.PickVisualMedia) and reads the selected receipt into app-managed bytes.
- The payment submission request currently has no paymentAttemptId field.
- The repository currently submits multipart payment evidence using the existing evidence endpoint; it does not first create a server-issued payment attempt.
- The student portal retrieves the student's profile photo through the authenticated photo endpoint. This retrieval path should remain intact.

### Cloudflare Worker / Firestore
- The Firestore payment handler currently creates a paymentSubmissions document with status: pending.
- It validates student identity, recipient activity, billing period and existing pending/paid submissions, but it does not check a payment-attempt ID or 30-minute expiry.
- The Firestore query executor exposes document creation and optional update, but no transactional compare-and-set operation. A one-use attempt must therefore be designed with concurrency/idempotency in mind rather than assuming a read-then-write check is atomic.
- The student bank-settings route reads existing active payment account records first. The configured CBE account must be verified in the live settings rather than duplicated in the database.

### Cloudflare Worker / D1
- A separate D1 payment-evidence route exists. The Worker chooses the Firestore handler only when a Firestore client exists and env.DB is absent; when D1 is configured, the D1 route is active.
- The D1 route also creates pending submissions and has active-period duplicate protection. It needs a persisted payment-attempt table and equivalent expiry/ownership checks before the new flow can be considered complete.

### Implementation gate
- Do not remove the Telegram webhook/photo-ingestion code yet. Although the student app already retrieves photos natively, the repository still needs an authenticated Android-native photo upload path confirmed end-to-end, and existing admin photo management must be regression-tested first.
- Do not hard-code the CBE account in the app. Verify the configured server-side payment account before enabling the student payment screen.
- No production data, live account settings, secrets, webhook configuration, or deployment have been changed by this audit.
## Implementation progress (23 December 2026)

- Added authenticated `POST /student/payment-attempts` to the Firestore payment route. It validates the student, beneficiary, billing period and existing active-period submissions, then persists a server-timed attempt with a 30-minute expiry.
- Updated Firestore payment evidence submission to require the attempt ID, validate payer/beneficiary/period/expiry, and bind the submission document ID to the attempt ID so a network retry cannot create a second submission for that attempt.
- The submission remains `pending`; this change does not approve or mark payments as paid.
- The deployed Cloudflare Worker architecture was inspected read-only. The currently deployed Worker has no D1 binding, so Firestore is the active backend path for the live service. The repository's dormant D1 fallback still needs parity if it is used in another environment.
- Android has not yet been wired to create and send the attempt ID. Until that client change is complete, the new backend enforcement is not compatible with the current app's payment submission request. Do not deploy this backend change by itself.
- No Worker deployment, Firestore migration, live payment-account edit, or Telegram webhook change was performed.

### Remaining before deployment
1. Add Android API/model/repository support for creating a payment attempt and attaching its ID to multipart and JSON evidence submissions.
2. Start the 30-minute timer before the student leaves the app to make the CBE transfer; show server-derived remaining time and expiry state.
3. Verify receipt persistence in R2 and payment submission visibility in the admin portal.
4. Add tests for attempt ownership, period/beneficiary mismatch, expiry, duplicate retries and existing active-period locks.
5. Confirm photo upload/retrieval and admin photo management, then remove only the obsolete Telegram student workflow.

## Implementation progress — Android integration started

- Added Android API support for authenticated `POST /student/payment-attempts`.
- Added payment-attempt response/request models and repository parsing.
- Added payment attempt ID to multipart receipt submissions and JSON fallback.
- Added ViewModel action to create the attempt before the student transfers.
- Added a 30-minute countdown to the student payment screen.
- The screen gates the transfer flow unless the configured beneficiary account matches the approved CBE account details.
- Receipt submission now requires a non-expired attempt ID; the Worker remains the final authority on expiry and ownership.

## Verification still required

- Run Android Gradle compilation and unit tests; no build has been run yet.
- Review payment attempt and evidence upload behavior, including Firestore write/update semantics and actual receipt-file persistence.
- Verify active CBE account configuration on the live server before enabling the student payment flow.
- Add/verify automated tests for expiry, payer/beneficiary/period mismatch, duplicate pending/paid periods, and idempotent retries.
- Complete Telegram student workflow removal only after native student-photo retrieval and admin photo upload/delete are verified.
- Keep this PR draft; do not deploy or merge until verification is complete.


## Live Worker verification and next release gates

- Inspected the actual deployed Cloudflare Worker source (production version 1.11.1). The deployed implementation already writes student receipt files to the `PAYMENT_EVIDENCE` R2 bucket, stores receipt metadata in Firestore, exposes an ADMIN-only payment queue and evidence-download endpoint, and supports ADMIN-only approve/reject decisions.
- The deployed Worker is a separately managed monolithic `worker.js`; the repository's `backend/cloudflare-worker/src/paymentRecipientFirestore.ts` is not the deployed entrypoint. Do not treat repository-only changes to that TypeScript module as production deployment.
- Uploaded Cloudflare Worker version 233 (`f5841666-c8c8-4530-b040-547ddf75e6a4`) with `POST /student/payment-attempts`, CBE account validation, a server-side 30-minute expiry, receipt-to-attempt ownership/period checks, and idempotent submission IDs. Cloudflare accepted and compiled the version; it is not deployed to production.
- The Android branch now calls the new endpoint and includes the attempt ID with receipt uploads. The Android Gradle build and tests have not yet been run.
- Before production rollout: test the uploaded Worker version URL using a real student session and admin session; verify the configured CBE account; test expired/mismatched attempts, duplicate periods and retry behavior; build/test Android; and verify native student-photo retrieval plus admin photo upload/delete before changing Telegram photo ingestion.
- Keep this PR draft and do not change the production deployment or Telegram webhook until the complete end-to-end checks pass.
