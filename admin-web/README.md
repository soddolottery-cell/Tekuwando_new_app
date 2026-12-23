# Biruk World Taekwondo — Admin Web Portal

This directory is the web frontend foundation for the academy management portal.

## Compatibility decisions
- Existing Android application remains unchanged.
- Existing production API base URL is reused: `https://biruk-taekwondo-api.biruktesfa8181.workers.dev/`.
- Authentication uses the existing staff endpoint `POST /auth/login` with `{ email, password }`.
- The web client sends the returned token as `Authorization: Bearer <token>`.
- No database schema, migration, or existing API contract is changed by this frontend.
- API permissions must remain authoritative on the Worker. Hiding a page in the browser is not a security boundary.

## Existing API routes referenced by the Android client
- `GET /health`
- `GET /students?page=&limit=&search=&status=`
- `GET /students/:studentId`
- `POST /students`
- `PATCH /students/:studentId`
- `GET /admin/student-applications`
- `POST /admin/student-applications/:applicationId/approve`
- `POST /admin/student-applications/:applicationId/reject`
- `GET /admin/payment-submissions`
- `GET /admin/payment-submissions/:submissionId/evidence`
- `POST /admin/payment-submissions/:submissionId/decision`
- `GET /admin/attendance`, `POST /admin/attendance`
- `GET /admin/staff`, `POST /admin/staff`, `PATCH /admin/staff/:staffId`
- `GET /admin/schedule`, `POST /admin/schedule`, `DELETE /admin/schedule/:scheduleId`
- `GET /admin/exams` and the existing exam-management routes
- `GET /admin/audit-logs`

The presence of a route in the Android client or repository does not prove that the current production Worker has it deployed. The UI must show an explicit unavailable/error state instead of fabricating data.

## Production route verification
The deployed Worker source currently confirms these portal operations:
- `POST /auth/login`
- `GET /students?limit=100&pageToken=...` (Firestore page-token pagination)
- `GET /admin/student-applications`
- `POST /admin/student-applications/:applicationId/approve`
- `POST /admin/student-applications/:applicationId/reject`
- `GET /admin/payment-submissions`
- `GET /admin/payment-submissions/:submissionId/evidence`
- `POST /admin/payment-submissions/:submissionId/decision`

The student directory now follows the Worker `nextPageToken` and loads further pages on demand. Payment review exposes evidence through the authenticated evidence endpoint before the administrator decides. Rejection notes are collected from the administrator.

The current deployed Worker source did not expose matching routes for the portal's attendance, exam, staff, schedule, or audit-log page endpoints during this inspection. Those navigation items remain hidden until their production routes and response contracts are confirmed. This avoids showing dead or speculative admin screens.

## Verified academy-wide student statistics

The deployed Worker also exposes `GET /admin/student-stats`. The dashboard now uses this server-side aggregate for:
- `totalStudents`: all student documents returned by the Worker aggregate.
- `statusCounts.ACTIVE` and `statusCounts.INACTIVE`.
- `genderCounts` and `beltCounts` are returned by the API for future dashboard breakdowns.

These statistics are sourced from the deployed Worker handler `getAdminStudentStats` and `summarizeAcademyStudents`; the browser does not infer academy-wide totals from the first page of the student directory. The endpoint currently does not calculate payment collection, attendance, age bands, pending applications, or fee-liability metrics. Those must not be presented as if they were included in this student aggregate.

## Dashboard data policy
A true academy-wide KPI dashboard needs a server-authoritative aggregate endpoint. The existing student list is paginated, so the browser must not calculate "total students" from one page. A future `GET /dashboard/summary` endpoint is a proposal only and must be reviewed against the deployed Worker and database before implementation.

## Security and privacy
- Session token is held in tab-scoped `sessionStorage`, not persistent local storage.
- Never put API secrets, Firebase service-account credentials, or Telegram bot tokens in this frontend.
- Health notes, guardian details, addresses and other sensitive fields must not be included in default lists or exports.
- All protected operations must be authorized by the API.
- Logout clears the tab session.


## Current role-access gate
The deployed Cloudflare Worker source was inspected through the Cloudflare account API and reports version `1.11.1`. Its live `ALLOWED_ROLES` list is `ADMIN`, `COACH`, `REGISTRATION_OFFICER`, and `STUDENT_ADMIN`; the portal currently admits only `ADMIN` for its full administrative workspace. The other staff roles have narrower or route-specific permissions and are not granted access to this full portal. The Worker remains the security authority and must enforce authorization on every request; browser-side navigation is only an additional usability gate.

A true academy-wide KPI dashboard needs a server-authoritative aggregate endpoint. The existing student list is paginated, so the browser must not calculate "total students" from one page. A future `GET /dashboard/summary` endpoint is a proposal only and must be reviewed against the deployed Worker and database before implementation.

## Security and privacy
- Session token is held in tab-scoped `sessionStorage`, not persistent local storage.
- Never put API secrets, Firebase service-account credentials, or Telegram bot tokens in this frontend.
- Health notes, guardian details, addresses and other sensitive fields must not be included in default lists or exports.
- All protected operations must be authorized by the API.
- Logout clears the tab session.


## Current role-access gate
The deployed Cloudflare Worker source was inspected through the Cloudflare account API and reports version `1.11.1`. Its live `ALLOWED_ROLES` list is `ADMIN`, `COACH`, `REGISTRATION_OFFICER`, and `STUDENT_ADMIN`; the portal currently admits only `ADMIN` for its full administrative workspace. The other staff roles have narrower or route-specific permissions and are not granted access to this full portal. The Worker remains the security authority and must enforce authorization on every request; browser-side navigation is only an additional usability gate.


## Hosting
This static admin portal is hosted on Cloudflare Pages at https://biruk-taekwondo-admin.pages.dev. Production deployments track the `admin-portal-foundation` branch and this directory.

Cloudflare Pages deployment watches all commits on this dedicated portal branch.
