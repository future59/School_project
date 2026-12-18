# PROGRESS

## Done

- [x] Stage 1 — Design docs (ER, workflows, API list, wireframes, day plan).
- [x] Stage 2 — Skeleton, built and verified:
      - `backend/` Spring Boot 3.5.16 + MyBatis-Plus 3.5.19 (Java 17 target, runs on JDK 26)
      - `frontend/` Vue 3 + Vite + Element Plus + Router + Pinia + Axios
      - `sql/schema.sql` + `sql/data.sql` (seed: 4 roles, 2 majors, 4 classes, categories for 2 terms)
      - `README.md` with setup steps and test accounts
      - Maven installed locally at `~/bin/maven` (no sudo needed)
      - `~/.m2/settings.xml` uses the Aliyun mirror (Maven Central is blocked on this network)
      - Verified: `mvn test` 2/2 green, `npm run build` OK, live smoke test
        (backend `/api/health` + frontend proxy both returned `{code:0,...}`)
- [x] Database live (2026-12-16): schema + seed data in `evaluation_db`.
      The backend connects with the local MySQL account `future`
      (env vars `DB_USERNAME`/`DB_PASSWORD`, README updated; the seed data
      was missing at first — only the empty schema existed — and was
      re-applied with `sql/data.sql`).
- [x] Stage 3 — Login, JWT, roles (2026-12-16), built and verified:
      - Backend: Spring Security (stateless) + jjwt 0.12.7; `JwtUtil` (HS256,
        24 h, D10), `JwtAuthFilter`, `SecurityConfig` (public: `/api/auth/login`,
        `/api/health`; 401/403 in the D12 envelope), `AuthService`/`AuthController`
        (`POST /api/auth/login`, `GET /api/auth/me`), `BusinessException` +
        `GlobalExceptionHandler`, `User` entity + `UserMapper`
      - Frontend: `LoginView`, Pinia `auth` store (token in localStorage),
        axios `request.js` (Bearer header + 401 → login redirect), `MainLayout`
        with role-filtered menus, router guard, placeholder pages per menu
      - Tests: `JwtUtilTest` (4), `AuthServiceTest` (4, uses the real seed hash
        of `123456`), `HealthControllerTest` (2, incl. 401 through the real
        security chain) — `mvn test` 11/11 green, `npm run build` OK
      - Live suite against MySQL, all green: admin/123456 → token (HS256,
        role ADMIN), wrong password → code 1001, `/me` with token → user info,
        `/me` with garbage token → 401, stu1 → STUDENT role

- [x] Stage 4 — Organization and users (2026-12-16), built and verified:
      - Backend: `Major`/`ClassInfo` entities + mappers, `MajorService`,
        `ClassService`, `UserService` with business rules (unique names/codes,
        advisor must be ADVISOR, rep must be CLASS_REP, students must belong
        to a class, users disabled instead of deleted, BCrypt on create/reset)
      - Controllers: `GET` for logged-in users, mutations ADMIN-only via
        `@PreAuthorize("hasRole('ADMIN')")` — first real permission checks
      - Frontend: `MajorsView`, `ClassesView` (advisor/rep dropdowns),
        `UsersView` (create/edit/enable/reset-password), central error toasts
      - Tests: `MajorServiceTest` (4), `ClassServiceTest` (5),
        `UserServiceTest` (4) — `mvn test` 24/24 green, `npm run build` OK
      - Live suite (15 checks) all green incl.: duplicate major → 2001,
        STUDENT as advisor → 2103, class-with-students delete → 2105,
        stu1 on admin endpoints → 403 twice, create user stu9 + login +
        password reset round-trip

- [x] Stage 5 — Categories and rules (2026-12-16), built and verified:
      - Backend: `Category` + `EvaluationTerm` entities/mappers, `CategoryService`
        (names unique per term, delete refused when applications exist, caps and
        weights in the DB never hard-coded), `TermService` (read-only list),
        controllers (`GET` any user, mutations ADMIN-only)
      - Frontend: `CategoriesView` with term selector (active term preselected),
        cap/weight/sort inputs, create/edit/delete
      - Tests: `CategoryServiceTest` (5) — `mvn test` 29/29 green,
        `npm run build` OK
      - Live suite (12 checks) all green incl.: duplicate name in same term →
        2301, same name in another term → allowed, negative cap → 400,
        stu1 → 403, update + verify, cleanup back to seed state

- [x] Stage 6 — Applications and attachments (2026-12-16), built and verified:
      - Backend: `Application` + `Attachment` entities/mappers, `ApplicationService`
        (submit -> PENDING_FIRST; a class rep's OWN application skips first
        review -> PENDING_SECOND; edit+resubmit only from RETURNED, clears
        points_approved; ownership checks everywhere), `AttachmentService`
        (PDF/JPG/PNG only, <= 5 MB, <= 5 per application, UUID names on disk,
        permission-checked download: owner / class rep of the class / advisor
        of the class / admin), `application.points_approved` column added
      - Frontend: `MyApplicationsView` (status tags, create/edit+resubmit
        dialogs, details dialog with upload/download/delete)
      - Tests: `ApplicationServiceTest` (7), `AttachmentServiceTest` (7,
        real temp dir) — `mvn test` 43/43 green, `npm run build` OK
      - Live suite (13 checks) all green incl.: submit statuses, .txt -> 2407,
        6 MB file -> 400, 6th attachment -> 2408, stranger download -> 2402,
        edit when not returned -> 2403, RETURNED -> edit+resubmit ->
        PENDING_FIRST with points_approved cleared. Demo data left in place:
        app 1 (stu1, PENDING_FIRST, 1 attachment), app 2 (rep1, PENDING_SECOND)

- [x] Stage 7 — Two-level review + MVP basic scoring (2026-12-16), built and verified:
      - Backend: `ReviewService` (ALL reviewer transitions in one class per the
        workflow rule: rep approve→PENDING_SECOND / reject / return; advisor
        approve→APPROVED + confirmed points / reject / return; batch approve
        validates all first, then applies; D7 double-review guard = one
        conditional UPDATE ... WHERE status = <from>, 0 rows → 2505 "already
        processed"), `ReviewRecord` history (insert-only) + history endpoint,
        `AccessScope` (rep/advisor scope shared by applications, attachments,
        reviews), `ApplicationAssembler` (shared join logic), queues
        `GET /api/reviews/first|second`
      - Scoring MVP: `ScoreService` + `GET /api/scores/mine` — total =
        base 0 + Σ min(Σ approved, cap) × weight − deductions 0, BigDecimal
        scale 2 HALF_UP (D2/D11); full version (base/deductions/rankings) in Stage 8
      - Frontend: `FirstReviewView`, `SecondReviewView` (batch approve, points
        input), `MyScoresView`, shared `ReviewTimeline` + status helper,
        history also shown to the student in their details dialog
      - Tests: `ReviewServiceTest` (12 incl. race guard, batch validation,
        history), `ScoreServiceTest` (3) — `mvn test` 60/60 green,
        `npm run build` OK
      - Live suite (19 checks) all green incl.: rep1 sees only own class,
        rep2/advisor2 queues empty, full approve chain, re-review → 2501,
        history rows correct, batch approve → 2, stu1 score = 13.50
        hand-checked, admin on /scores/mine → 403
      - **MVP demo works end-to-end: submit → review → approve → score**

- [x] Stage 8 — Base scores, deductions, full scoring, rankings (2026-12-16),
      built and verified:
      - Backend: `BaseScoreService` (upsert per student/term + Excel import
        with per-row error reporting), `DeductionService` (CRUD + Excel
        import), full `ScoreService` (base + bonus − deductions, D3 rankings
        by class/major with sequential tie-broken ranks), EasyExcel 4.0.3,
        `GET /api/classes/{id}/students` roster, user `id` added to login/me
      - Scope everywhere: advisor → assigned classes only, admin → any,
        class rep → own class rankings; frontend class dropdowns filter
        by advisorId
      - Frontend: `BaseScoresView` (inline edit, template download, import
        with error list), `DeductionsView` (create/delete/import),
        `RankingsView` (class + major tabs, medal tags for top 3)
      - Tests: `ScoreServiceTest` (+base/deductions/ranking tie-break),
        `BaseScoreServiceTest` (real .xlsx round-trip), `DeductionServiceTest`
        (real .xlsx) — `mvn test` 71/71 green, `npm run build` OK
      - Live suite (18 checks) all green incl.: scope 2603s, Excel import
        of a hand-built .xlsx (1 imported, 2 row errors), stu1 total
        88.00 + 13.50 − 2.00 = 99.50, class/major rankings with D3
        tie-breaks, template download, roster, delete round-trip

- [x] Stage 9 — Excel export (2026-12-17), built and verified:
      - Backend: `ExportService` + `GET /api/exports/class-ranking` and
        `GET /api/exports/student-report` (EasyExcel .xlsx; ranking sheet =
        the D3-ranked rows; report = student info + category breakdown +
        deduction details + totals), `ScoreService.scoreForStudent`
        (scope: self / advisor of the class / admin), scope re-checked on
        every export
      - Frontend: "Export Excel" button on RankingsView, "Export my report"
        on MyScoresView
      - Tests: `ExportServiceTest` (real .xlsx round-trip, content asserted),
        `ScoreServiceTest` +2 scope tests — `mvn test` 75/75 green,
        `npm run build` OK
      - Live suite: both exports contain the right content (Rank/Li Hua/99.5
        etc., verified by unzipping and grepping the XML), denied scopes →
        2603 envelopes, regression green after the Content-Type fix below

- [x] Stage 10 — Testing & security pass (first half, 2026-12-17):
      - Permission JUnit tests through the REAL security chain:
        `SecurityPermissionTest` (admin 200 / student 403 / rep 403 /
        anonymous 401; only mappers mocked — no DB needed)
      - Security audit done and written up in `docs/SECURITY-CHECKLIST.md`
        (16 rules, each with where it is enforced + how it was checked,
        plus honest known limits)
      - Fix applied: nobody can disable their OWN account (2604) — no more
        self-lockout; UsersView disables that button with a tooltip
      - Extra tests: attachment download allowed for rep/advisor of the class,
        UserService self-disable guard — `mvn test` 84/84 green,
        `npm run build` OK
      - Live: self-disable → 2604, disabled login → 1002, re-enable OK,
        student on /api/users → 403
      - PENDING (Day 8): peer-test Git Issues — none filed yet, fix when
        they arrive

- [x] Stage 11 — Report, slides, demo script, defense practice materials
      (2026-12-18):
      - `docs/10-final-report.md` — full report incl. the rubric's required
        AI-usage section (tools, modules, 11 bugs found & fixed, verification)
      - `docs/slides/defense-slides.pptx` — 13 slides, redesigned
        (2026-12-18): full design system, drawn architecture + state-machine
        diagrams, test-count chart, podium-style flows; verified by
        LibreOffice render + text-layout checks; regenerable script kept in
        `docs/slides/gen-slides.mjs`
      - `docs/11-demo-script.md` — minute-by-minute 5–8 min defense flow
        incl. instructor-requested edge cases
      - `docs/12-defense-qa.md` — per-file talking points, 13-question
        answer bank, 5 live micro-modification drills
      - README docs list updated
      - Git history verified: per-stage commits across Dec 16–17 ✓

- [x] Optional extra — ECharts dashboard (2026-12-18), built and verified:
      - Backend: `GET /api/dashboard` (ADMIN/ADVISOR): headline counts,
        applications by status and by category, average total per class
        (advisor → own classes only; averages reuse ScoreService.classRanking
        so the formula and scope checks are not duplicated)
      - Frontend: `EChart.vue` wrapper + role-aware Home page — managers get
        stat cards + status pie + category bar + class-average bar; students
        get their own applications pie + total score card
      - Tests: `DashboardServiceTest` (2) — `mvn test` 86/86 green,
        `npm run build` OK
      - Live: admin dashboard correct (7 students / 6 applications /
        averages incl. CS Class 1 47.38), advisor1 sees only CS classes,
        student → 403

- [x] UI polish pass (2026-12-18):
      - Login: gradient background, logo, card, remembered username
      - MainLayout: brand block, header shows the current page, user chip with
        avatar dropdown (info + logout), PENDING-count badges on the review
        menu items
      - Global: main.css (cards, striped tables, dialog radius, headings),
        route fade transitions, shared StatusTag component (colored dot + tag)
      - My Scores: dark gradient total card + per-category progress bars
        (share of possible contribution)
      - Rankings: top-3 podium cards with medals
      - `npm run build` OK; no backend changes
- [x] Design & QoL pass 2 (2026-12-19):
      - Dark mode (Element Plus dark vars + custom surface overrides),
        persisted toggle in the header; ECharts re-init on theme change
      - Collapsible sidebar (persisted, icon-only mode with tooltips)
      - Element Plus icons: every menu item, key buttons, logout, theme,
        fold, batch approve, refresh
      - Login redirects back to the page the user originally wanted;
        last username remembered
      - Dashboard: date greeting + role-aware quick actions (advisor:
        Second Review with pending badge; students: New application)
      - All tables: striped + friendly empty states
      - `npm run build` OK; no backend changes

## Where we stopped (2026-12-18, Day 5)

Everything is built — all required features plus the optional ECharts
dashboard and the UI polish pass. The Day 6 CHANGE REQUEST arrives
tomorrow — paste it here and we will show its effect on
DB/backend/frontend/tests, then implement it step by step. Day 8 =
peer testing.

## Next

1. **User: commit Stage 11.**
2. **User: mark D1–D12 as ✓ in `docs/01-er-diagram.md`** (they are all
   implemented — the doc still says "proposals").
3. **Day 6 (Dec 19): paste the instructor's change request here.**
4. **Day 8 (Dec 21): peer testing** — file 3–5 issues on a classmate's
   repo; fix the issues filed against this one.
5. Practice the defense out loud with `docs/11-demo-script.md` +
   `docs/12-defense-qa.md`.

## Known problems / open questions

1. D1–D12 still unconfirmed (D2 sum-then-cap, D3 tie ranking, D4 one advisor
   per class, D7 conditional update, D8 5MB/5 files, D10 24h JWT).
2. Frontend build warns "chunk > 500 kB" because Element Plus is fully
   imported — acceptable for this project; can be optimized later if wanted.
3. Git repo: pushed to github.com/future59/School_project, but Stages 1–3
   went up as ONE "Initial project commit" — commit per stage from now on.
4. `JWT_SECRET` uses a dev-only default from application.yml — fine locally,
   must be set via environment in any real deployment.
5. The backend uses the personal MySQL account `future` instead of a
   dedicated app user — fine for the course; mention in the defense report.
