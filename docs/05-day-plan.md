# Personal 10-Day Plan

Rubric checkpoints: Day 2 design review · Day 5 MVP + git check · Day 6 change
request · Day 8 peer testing · Day 10 live defense. Git commits every day, by
feature/stage — never bulk dumping.

| Day | Stage | Work | Rubric checkpoint |
|-----|-------|------|-------------------|
| 1 (Dec 14) | 1 — Design | ER diagram, workflows, API list, wireframes, this plan; git repo init + first commit | — |
| 2 (Dec 15) | 2 — Skeleton | Backend + frontend run, `sql/schema.sql` + `sql/data.sql`, README with setup + test accounts | **Design review** (docs from Day 1) |
| 3 (Dec 16) | 3 — Login & roles | Login, JWT, BCrypt, role-based menus, `GET /auth/me`, permission checks skeleton | commit |
| 4 (Dec 17) | 4 + 5 — Org, users, categories | Majors/classes/users + advisor/class-rep assignment; categories & rules (cap/weight); seed data | commit |
| 5 (Dec 18) | 6 + 7 — Applications & two-level review | Submit/attachments, review state machine, history, batch approve, basic score total | **MVP demo + git check** |
| 6 (Dec 19) | Change request | Instructor gives 1–2 changes → show effect on DB/backend/frontend/tests → implement step by step | **Change request received** |
| 7 (Dec 20) | 8 — Full scoring | Base scores + deductions (manual + Excel import), full formula, class & major rankings, breakdown page | commit |
| 8 (Dec 21) | 9 + peer testing | Excel export (class sheet + student report) | **Peer test my system; I file 3–5 issues on a classmate's repo** |
| 9 (Dec 22) | 10 — Testing & security | Fix my Git Issues from Day 8; JUnit for transitions/permissions/scoring; security pass | **Issues closed** |
| 10 (Dec 23) | 11 — Defense | Report (incl. AI usage log), slides, demo script, defense practice | **Live defense 5–8 min** |

## Daily rhythm (≈ 5–6 h)

1. Read `docs/PROGRESS.md` (done / next / known problems).
2. Build the stage; run backend tests + manual demo; commit at the end of the day.
3. Update PROGRESS.md + AI_USAGE_LOG.md.

## Risks & buffers

- **Days 4–5 are the most packed** (two stages each). If Day 4 slips, categories
  (stage 5) can move to the morning of Day 5 — review must still work by the demo.
- **Day 6 change request** may touch any layer; keep the code simple (DTOs,
  one ReviewService, formula in one class) so changes stay small.
- **No new libraries** without asking; ECharts only after all required features work.
- Extra time after Day 7 goes to ECharts (optional), edge cases, and defense practice.
