# ER Diagram & Database Design

Day 2 design review deliverable. Topic: **Student Comprehensive Evaluation & Conduct Credit Management System**.

## Proposed design decisions (confirm before Day 2)

| # | Decision | Choice | Why |
|---|----------|--------|-----|
| D1 | Base score scale | 0–100, DECIMAL(5,2) | Standard academic scale |
| D2 | Multiple applications in one category | Sum approved points first, then cap at the category cap | Cap applies to the category total, not each application |
| D3 | Tie ranking | Sort total DESC, base DESC, deductions ASC, student_no ASC; sequential ranks (1,2,3…) | Deterministic, simple to explain and test |
| D4 | Advisor ↔ class | `class.advisor_id` — one advisor per class, set by admin | Simplest model that satisfies "assigned classes" |
| D5 | Class rep | `class.class_rep_id` — one rep per class, set by admin | Simple; first review filters by `class_id` |
| D6 | Evaluation term | `evaluation_term` table with `is_active`; all data scoped to a term | Formula and rankings are per term |
| D7 | Prevent double review | Conditional `UPDATE … WHERE id = ? AND status = ?`; 0 rows affected → "already processed" | One mechanism, inside the single ReviewService, easy to defend |
| D8 | Attachments | PDF/JPG/PNG only, ≤ 5 MB, ≤ 5 per application; stored name = UUID + extension; original name kept in DB | Matches the brief's file rules |
| D9 | Deductions | Separate table: amount + reason, entered by advisor/admin for their classes | The formula subtracts deductions; they are not a bonus category |
| D10 | JWT | One access token, 24 h expiry, no refresh token | Simple; re-login on expiry |
| D11 | Decimals | BigDecimal in Java, DECIMAL in MySQL, scale 2, HALF_UP | Exact score arithmetic |
| D12 | Response format | `{ code, message, data }` + global exception handler | One response format everywhere |

## Entities

| Table | Key fields | Notes |
|-------|-----------|-------|
| `evaluation_term` | id, academic_year ("2026-2027"), semester (1/2), is_active | One active term at a time |
| `major` | id, name, code | |
| `class` | id, name, major_id, advisor_id (FK user, nullable), class_rep_id (FK user, nullable) | D4, D5 |
| `user` | id, username (unique), password_hash (BCrypt), real_name, role (STUDENT/CLASS_REP/ADVISOR/ADMIN), student_no (nullable), enabled | Single role column; CLASS_REP also gets all STUDENT abilities in code |
| `category` | id, term_id, name, description, points_cap DECIMAL(10,2), weight DECIMAL(6,4), sort_order | Caps/weights in DB, admin-edited, never hard-coded |
| `application` | id, student_id, term_id, category_id, title, description, points_requested DECIMAL(10,2), status, created_at, updated_at | Status machine in 02-workflows |
| `attachment` | id, application_id, original_name, stored_name, content_type, size, uploaded_at | D8; stored on local disk under `uploads/` |
| `review_record` | id, application_id, reviewer_id, from_status, to_status, action (APPROVE/REJECT/RETURN), comment, created_at | Immutable history of every action |
| `base_score` | id, student_id, term_id, score DECIMAL(5,2), entered_by, created_at | Unique (student_id, term_id) |
| `deduction` | id, student_id, term_id, amount DECIMAL(10,2), reason, entered_by, created_at | Many per student per term |

Passwords are hashed with BCrypt and never serialized into any response (DTOs exclude the field).

## Diagram

```mermaid
erDiagram
    EVALUATION_TERM ||--o{ CATEGORY : defines
    EVALUATION_TERM ||--o{ APPLICATION : scopes
    EVALUATION_TERM ||--o{ BASE_SCORE : scopes
    EVALUATION_TERM ||--o{ DEDUCTION : scopes

    MAJOR ||--o{ CLASS : contains

    USER ||--o{ CLASS : "advises (advisor_id)"
    USER ||--o{ CLASS : "represents (class_rep_id)"
    USER ||--o{ APPLICATION : "submits (student)"
    USER ||--o{ REVIEW_RECORD : "performs (reviewer)"
    USER ||--o{ BASE_SCORE : "receives (student)"
    USER ||--o{ DEDUCTION : "receives (student)"

    APPLICATION }o--|| CATEGORY : "belongs to"
    APPLICATION ||--o{ ATTACHMENT : "has"
    APPLICATION ||--o{ REVIEW_RECORD : "logs"

    CLASS ||--o{ USER : "enrolls (via class_id on user? NO - see note)"
```

> Note: a student's class membership is stored as `class_id` on `user` for students
> (simple FK; students belong to exactly one class). `class_rep_id` / `advisor_id`
> on `class` point to the users that act for the class.

## Score formula (implemented in one service, tested with JUnit)

```
total = base_score
      + Σ per category: min( sum(approved points in category), category.points_cap ) × category.weight
      − Σ deductions
```

- Only `APPROVED` applications count (D2).
- All arithmetic uses BigDecimal with scale 2, HALF_UP (D11).
- Tie ranking per D3.
