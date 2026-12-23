# Biruk World Taekwondo — Security review notes

## Firestore client rules

`firestore.rules` is a restrictive client-SDK policy:
- No unauthenticated/public reads or writes.
- Direct client writes to students, payment submissions, payment locks, applications, belt history and audit logs are denied.
- Authenticated active ADMIN users may read the named admin collections.
- Every other collection is denied by default.

These rules are not yet deployed to Firebase. This repository currently has no Firebase CLI configuration or confirmed rules deployment pipeline. Apply them only after checking that the Android app and other clients use the Worker API rather than direct Firestore SDK reads; the policy intentionally blocks unreviewed direct client access.

## Important Firestore distinction

The production Worker accesses Firestore through its server credentials / Firestore REST API. Firestore Security Rules do not constrain privileged server credentials. Therefore the Worker must independently authenticate every request, authorize the role, validate the complete request, and write audit records. The rules file is defense-in-depth for client SDK access, not a replacement for Worker authorization.

## Findings from production Worker v1.11.1 inspection

- Authentication verifies Firebase ID tokens and loads an ACTIVE `userRoles/{uid}` record.
- Allowed backend roles are currently `ADMIN`, `COACH`, `REGISTRATION_OFFICER`, and `STUDENT_ADMIN`; there is no native `STAFF` or `VIEWER` role.
- `STUDENT_ADMIN` is explicitly restricted to GET/POST `/students` and GET/PATCH `/students/{id}`.
- Payment decisions and belt promotions explicitly require `ADMIN`.
- Payment decision writes use Firestore update-time preconditions, which help prevent two admins from deciding the same pending submission concurrently.
- Payment rejection notes are currently optional, and payment decision records do not show a corresponding audit-log write in the inspected decision function.
- Belt promotion requires master-coach approval and validates the next belt in the server's belt sequence.
- No student DELETE route was found in the inspected production Worker dispatcher; deletion should remain unavailable until a separately authorized, audited, soft-delete implementation is added.
- Worker JSON responses currently use `Access-Control-Allow-Origin: *`. Student list and profile routes call `requireAuthorized`, so they are not public anonymous endpoints; CORS should still be narrowed to approved portal/app origins.
- Server-side student validation currently checks name length, phone length, DOB string format, and gender enum. It does not fully validate calendar dates/future DOB, enforce the Ethiopian `09XXXXXXXX` phone format, or apply explicit length limits to every optional field.
- The Worker currently allows `COACH`, `REGISTRATION_OFFICER`, and `STUDENT_ADMIN`, but the portal role model requested here is not implemented end-to-end. The production Worker does not accept a native `STAFF` or `VIEWER` role.
- The manual-payment endpoint explicitly returns 403 unless the caller is `ADMIN`; the portal therefore hides Add Payment for Staff rather than pretending the requested permission works.

## Required backend work before enabling Staff / Viewer

1. Introduce explicit server-side role mapping and route permissions for ADMIN, STAFF and VIEWER. Do not rely on hidden buttons or sessionStorage roles.
2. Keep payment verification, belt upgrades and student deletion ADMIN-only.
3. Allow STAFF only the approved student registration/edit and payment-entry routes; do not allow payment verification.
4. Add a read-only VIEWER role with read routes only.
5. Require a non-empty rejection reason for REJECT decisions.
6. Add an immutable audit event in the same Firestore commit as each payment decision, belt promotion, and any deletion.
7. Keep compare-and-set update preconditions and add idempotency keys / duplicate checks to create operations.
8. Validate request shape, fields, ranges, dates, enum values, and file types/sizes on the Worker before writing.
9. Narrow CORS to the production admin portal and explicitly required app origins.
10. Test anonymous, Staff, Viewer, and Admin requests against the deployed Worker before enabling these roles.

## Backup

The portal's session export is not a full database backup. A genuine backup needs a server-side export endpoint or scheduled export with access control, integrity checks, retention, and restore testing.


## Critical remediation finding — exposed maintenance credential

A production Worker source inspection found a hard-coded credential guarding a one-time Telegram webhook repair route. A credential embedded in Worker source is not a safe secret boundary and may be exposed through source/version access or logs. Treat that credential as compromised.

Immediate actions required:
1. Rotate/revoke the exposed credential and any related maintenance access.
2. Remove the one-time maintenance route from the Worker entirely; do not replace it with another query-string secret.
3. If webhook repair is needed again, use an authenticated, ADMIN-only operational endpoint or the Telegram Bot API from a controlled deployment/admin environment.
4. Review Worker versions, source history, logs, and repository history for other embedded credentials. Store credentials only as Worker secrets.
5. Verify the old route returns 404 after remediation and confirm the Telegram webhook remains configured.

This finding is recorded for remediation; the live Worker has not been changed in this review. Do not consider the backend security-hardened until the credential is rotated and the route is removed.
