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

## Where we stopped (2026-12-16)

Backend runs detached (`nohup`, log in /tmp/evaluation-backend.log) with the
`future` DB account; frontend dev server on 5173. User is browser-testing the
login flow. Next: their review + commit, then Stage 4.

## Next

1. **User: browser test** — login as `admin` / `123456` (all admin menus),
   log out, login as `stu1` (only STUDENT menus).
2. **User: review + commit** (suggested message below Stage 3 in the chat).
3. Stage 4 — Organization and users (majors, classes, users, assignments).
4. **User: confirm D1–D12** (still open — see Known problems 1).
5. **User: git init + push to GitHub/Gitee** — Day 5 git check needs
   daily commits; the folder is still not a repository.

## Known problems / open questions

1. D1–D12 still unconfirmed (D2 sum-then-cap, D3 tie ranking, D4 one advisor
   per class, D7 conditional update, D8 5MB/5 files, D10 24h JWT).
2. Frontend build warns "chunk > 500 kB" because Element Plus is fully
   imported — acceptable for this project; can be optimized later if wanted.
3. Git repo not yet initialized in this folder (user does commits).
4. `JWT_SECRET` uses a dev-only default from application.yml — fine locally,
   must be set via environment in any real deployment.
5. The backend uses the personal MySQL account `future` instead of a
   dedicated app user — fine for the course; mention in the defense report.
