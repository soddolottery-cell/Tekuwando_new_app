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
