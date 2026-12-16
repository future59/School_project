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

## Where we stopped (2026-12-16)

Stage 5 verified end-to-end; Day 4 (Stages 4+5) is complete. Backend runs
detached with the `future` DB account; frontend on 5173. Next: user review +
commit, then Day 5 = Stages 6+7 (applications & two-level review) — the MVP
demo + git check day.

## Next

1. **User: browser test + commit Stages 4 and 5** (separate commits!).
2. Stage 6 — Applications and attachments (submit/edit/resubmit, upload rules).
3. Stage 7 — Two-level review (state machine, history, batch approve) — the
   Day 5 MVP: submit → review → approve → score must work in a demo.
4. **User: confirm D1–D12** (still open — see Known problems 1).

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
