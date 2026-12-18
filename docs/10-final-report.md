# Final Report — Student Comprehensive Evaluation & Conduct Credit Management System

10-day individual project (Topic 6, Advanced) · repo: github.com/future59/School_project

## 1. Project overview

Students submit bonus-point applications with attachments; applications pass a
two-level review (class rep → advisor); the system computes each student's
comprehensive score — base score plus capped-and-weighted bonus points minus
conduct-credit deductions — and produces rankings by class and by major.

Four roles with real backend-enforced permissions:

| Role | Abilities |
|------|-----------|
| STUDENT | submit/edit/resubmit own applications, upload attachments, track status, see own score breakdown, export own report |
| CLASS_REP | everything a student can do, plus first review of their own class only |
| ADVISOR | second (final) review of assigned classes incl. batch approve and point confirmation; enter/import base scores and deductions; rankings and Excel exports |
| ADMIN | manage majors, classes, users and role assignments; categories and scoring rules; base scores and deductions for any class |

## 2. System requirements

**Functional:** login with role-based menus · organization and user management ·
category & rule configuration (caps/weights in the database) · applications with
attachments and live status · two-level review with immutable history ·
base score and deduction entry and Excel import · automatic scoring, rankings,
itemized breakdown · Excel export (class ranking sheet + individual report).

**Non-functional / engineering rules:** one response format `{code, message,
data}` + global exception handler · backend permission check on EVERY endpoint ·
no password hashes in any response · attachments restricted (PDF/JPG/PNG, ≤5 MB,
≤5 per application, server-side rename, permission-checked download) · secrets in
environment variables · reproducible setup (README + SQL scripts + seed accounts).

## 3. Architecture

Three tiers:

```
Vue 3 + Vite (5173)  --/api-->  Spring Boot 3 (8080)  -->  MySQL 8 (3306)
  Element Plus                    Spring Security + JWT
  Pinia / Router / Axios          controller → service → mapper
                                  MyBatis-Plus, EasyExcel
```

- **Auth:** stateless JWT (HS256, 24 h). Login verifies BCrypt hashes; every
  request carries `Authorization: Bearer <token>`; `JwtAuthFilter` puts username
  and `ROLE_*` into the SecurityContext; `@PreAuthorize` guards endpoints and
  services re-check data scope (which class/student a record belongs to).
- **Layers:** controller (HTTP, DTOs, validation) → service (business rules) →
  mapper (MyBatis-Plus). DTOs for every request/response.
- **Error handling:** business errors → HTTP 200 with a business code;
  validation → 400; authentication → 401; authorization → 403; unexpected → 500.
  All in the same envelope, including file downloads.

## 4. Database design

11 tables (full ER diagram in `docs/01-er-diagram.md`): `evaluation_term`,
`major`, `class`, `user`, `category`, `application`, `attachment`,
`review_record`, `base_score`, `deduction` — the 11th is the term table that
scopes everything.

Design decisions implemented (D1–D12):

- D1 base score 0–100 · D2 cap applies to the SUM of a category's approved
  points · D3 tie ranking: total DESC, base DESC, deductions ASC, student
  number ASC, sequential ranks · D4 one advisor per class · D5 one rep per
  class · D6 all data belongs to an evaluation term · D7 conditional UPDATE
  prevents double review · D8 attachment rules · D9 deductions as a separate
  table · D10 one 24-hour JWT, no refresh · D11 BigDecimal/DECIMAL scale 2
  HALF_UP · D12 the response envelope.

## 5. Core workflows

Review state machine (all reviewer transitions in ONE class, `ReviewService`):

```
submit ──> PENDING_FIRST ──rep approve──> PENDING_SECOND ──advisor approve──> APPROVED
                │ rep reject/return               │ advisor reject/return
                v                                 v
             REJECTED / RETURNED              REJECTED / RETURNED
  RETURNED ──student edits──> back to the initial status, approved points cleared
  (a class rep's OWN application skips first review and starts PENDING_SECOND)
```

Every action appends an insert-only `review_record` row (who, when, action,
comment). Double review is prevented by one conditional
`UPDATE … WHERE id = ? AND status = ?` — a second reviewer matches 0 rows.

## 6. Scoring and rankings

```
total = base score
      + Σ per category: min( Σ approved points, category cap ) × weight
      − Σ deductions
```

Only APPROVED applications of the active term count; caps and weights live in
the database and are edited by the admin; all arithmetic uses BigDecimal with
scale 2 and HALF_UP. Rankings by class and by major use the D3 tie-break.

## 7. Security measures

Full audit in `docs/SECURITY-CHECKLIST.md` (16 rules, each with enforcement
point and verification). Highlights: backend checks on every endpoint, data
scope checks in one place (`AccessScope`), ownership checks on student data,
double-review guard, BCrypt password storage, no password hashes in responses,
no path traversal on uploads, no SQL injection (parameterized queries), uniform
error envelopes that never leak existence of records, self-disable protection
(2604), stateless-JWT rationale for disabled CSRF.

## 8. Testing

- **84 automated tests, all green** (`mvn test`):
  - status transitions: `ReviewServiceTest` (12) incl. the D7 race guard and
    batch validation, `ApplicationServiceTest` (9) resubmit rules
  - permissions: `SecurityPermissionTest` (5) through the REAL security chain
    (login → JWT → @PreAuthorize → 403 envelope) with mocked mappers only;
    scope tests in every service test class
  - score calculation: `ScoreServiceTest` (8) incl. sum-then-cap, HALF_UP
    rounding, base + deductions, D3 tie-break order
  - file rules: `AttachmentServiceTest` (9) incl. real files on a temp disk
  - Excel: `BaseScoreServiceTest`/`DeductionServiceTest`/`ExportServiceTest`
    do REAL .xlsx round-trips through EasyExcel
- **Live API suites after every stage** (curl + MySQL verification): scopes,
  race re-review, import error rows, formula totals hand-checked, exports
  verified by unzipping the xlsx.
- Edge cases an instructor can trigger live: unauthorized access (403), wrong
  role (403/2603), double review (2501/2505), duplicate names (2001/2101/2201/
  2301), invalid input (400), oversized/6th attachment (400/2408), edit when not
  returned (2403), disabled account login (1002).

## 9. Reproducible setup

README.md documents prerequisites, one-command database setup
(`sql/schema.sql` + `sql/data.sql`), backend/frontend run commands, test
accounts for every role (password 123456), and the API quick check.

## 10. AI usage log (rubric requirement)

**(a) Tools:** Claude Code (deepseek-v4-pro) as mentor/pair programmer.

**(b) Modules:** all of them — design docs (Stages 1–2), backend services and
security (Stages 3–10), frontend views, SQL, tests, and this report. Every
stage was built, run and explained before being committed; commits are mine.

**(c) Bugs/design flaws generated by AI — all found, fixed and verified:**

| # | Bug | Found by | Fixed by |
|---|-----|----------|----------|
| 1 | Pinned non-existent Spring Boot 3.5.4 | build failure | verified real versions on the mirror |
| 2 | Maven Central unreachable → Aliyun mirror config | build failure | `~/.m2/settings.xml` |
| 3 | `JwtAuthFilter` broke the `@WebMvcTest` slice | `mvn test` | full-context test, now stronger (asserts 401) |
| 4 | jjwt negotiated HS384 while docs claimed HS256 | decoding the live token | pinned `Jwts.SIG.HS256` |
| 5 | Mockito untyped `any()` ambiguous against BaseMapper overloads | test compile | typed matchers |
| 6–8 | MP "lambda cache" missing in plain unit tests (3 test classes) | `mvn test` | `TableInfoHelper.initTableInfo` init |
| 9 | `rank()` sorted the caller's list in place | `mvn test` | sort a copy |
| 10 | Score tests expected a MOCK to filter SQL | `mvn test` | assert the captured wrapper's SQL filters |
| 11 | Export controllers set xlsx Content-Type before the service ran → error envelope broke (misleading 401) | live suite + backend log | service returns bytes; headers set only on success |

**(d) How verified:** `mvn test` after every change (currently 84/84 green),
`npm run build`, and live curl+MySQL suites after every stage; full history in
`docs/AI_USAGE_LOG.md`.

I am personally responsible for every line: all code was built, run, tested and
explained before committing, and every module is demoed live at the defense.

## 11. Known limits / future work

- No login rate limiting; dev-only JWT secret default (must be env var in
  production); file type checked by extension/content-type, not magic bytes;
  rankings computed in-memory per request (fine at course scale);
  no i18n (English UI); ECharts dashboards deferred (optional, after all
  required features — which are complete).
