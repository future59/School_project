# Defense Demo Script (5–8 minutes)

Servers running (README commands), browser at http://localhost:5173,
a second window open on the code (VS Code). All passwords are `123456`.

## Part 1 — Live demo (3–5 min)

### 1. Login & roles (30 s)

- Login as `stu1` → show the STUDENT menu (only student items).
- Log out, login as `rep1` → menu grows by **First Review**; login as
  `advisor1` → **Second Review / Base Scores / Deductions / Rankings**;
  `admin` → everything. Say: *"menus are filtered by role, but the real
  checks are on the backend — watch."*

### 2. Review workflow (60 s)

- Login `rep1` → **First Review** → "Campus cleaning day" (stu9) is waiting.
  Open it → attachments → Approve with a comment.
- Login `advisor1` → **Second Review** → "Library volunteer" (stu2) is
  waiting → set approved points → **Approve (final)**.
- Try to review the same application again → the toast refuses
  ("not waiting for your review") — the D7 conditional-update guard.

### 3. Student view (45 s)

- Login `stu1` → **My Applications**: APPROVED (2), REJECTED (1) and the
  rejection comment visible in the history timeline.
- **My Scores**: total **98.00** — walk the breakdown row by row
  (base 88 + 1.50… no: Volunteer min(4,10)×0.5 = 2.00 + Competition
  min(10,15)×1.0 = 10.00 − deduction 2.00).
- **Export my report** → open the xlsx.

### 4. Scores & rankings (45 s)

- Login `advisor1` → **Base Scores** → edit a score inline → **Deductions**
  → add one → **Rankings** → class tab → Li Hua #1 → **Export Excel**.

### 5. Instructor-requested edge cases (60 s — be ready for any)

| Ask | Do |
|-----|----|
| unauthorized access | login `stu1`, open DevTools → call `GET /api/users` → 403 envelope |
| duplicate submission | create a major/category/username that exists → toast shows the code |
| invalid input | submit an application with 0 points → 400 "Points must be greater than zero" |
| file rules | upload a `.txt` as an attachment → 2407 "Only PDF, JPG and PNG" |
| double review | second approve on a processed application → refused |
| wrong role on data | `advisor2` opens SE data only; CS class → 2603 envelope |

## Part 2 — Code walkthrough & Q&A (2–3 min)

Keep one file open per beat (talking points per file are in
`docs/12-defense-qa.md`):

1. **JwtAuthFilter + SecurityConfig** — 30 s: token → SecurityContext →
   permitAll rules → 401/403 envelopes.
2. **ReviewService.applyTransition** — 30 s: the conditional UPDATE and the
   history insert.
3. **ScoreService** — 30 s: the formula, D2 sum-then-cap, D3 comparator.
4. **AttachmentService** — 30 s: type/size/count, UUID rename, download
   permission check.

If asked for a **live micro-modification**, pick from the practice list in
`docs/12-defense-qa.md` — e.g. change the tie-break order or a validation
message, restart nothing, show the change.

## Numbers to have on your tongue

- 84 tests green · 11 tables · 5 statuses · 7 transitions · 4 roles
- formula: `base + Σ min(Σ approved, cap) × weight − deductions`
- stu1 demo total: **98.00** · D3 order: total → base → deductions → studentNo
