# Workflows & Business Flowcharts

Day 2 design review deliverable.

## 1. Use cases (actors → goals)

| Actor | Goals |
|-------|-------|
| STUDENT | Submit/edit/resubmit own applications, upload attachments, track status, see own score breakdown |
| CLASS_REP | Everything a student does + first review of applications from their own class only |
| ADVISOR | Second (final) review for assigned classes, batch approve, confirm points, enter/import base scores and deductions |
| ADMIN | Manage majors, classes, users, role assignments, categories, scoring rules, terms; enter/import base scores and deductions for any class |

## 2. Review status machine

All transitions live in ONE service class (`ReviewService`). Any transition not drawn here is refused.

```mermaid
stateDiagram-v2
    [*] --> PENDING_FIRST : student submits
    [*] --> PENDING_SECOND : class rep submits own application

    PENDING_FIRST --> PENDING_SECOND : class rep APPROVES
    PENDING_FIRST --> REJECTED : class rep REJECTS
    PENDING_FIRST --> RETURNED : class rep RETURNS

    PENDING_SECOND --> APPROVED : advisor APPROVES
    PENDING_SECOND --> REJECTED : advisor REJECTS
    PENDING_SECOND --> RETURNED : advisor RETURNS

    RETURNED --> PENDING_FIRST : student edits and resubmits

    APPROVED --> [*]
    REJECTED --> [*]
```

Rules:
- Class rep reviews only `PENDING_FIRST` applications where `student.class_id = rep's class_id`.
- Advisor reviews only `PENDING_SECOND` applications where `student.class_id = advisor's assigned class`.
- A class rep's own application skips first review and is created as `PENDING_SECOND`.
- Double processing is blocked by conditional update (D7): the second reviewer's
  `UPDATE … WHERE status = ?` affects 0 rows and the service throws a clear error.
- Every action appends a `review_record` row (who, when, action, comment).

## 3. End-to-end review flow (submission → final state)

```mermaid
flowchart TD
    S[Student creates application<br/>+ attachments] --> C{Is the student<br/>the class rep?}
    C -- no --> P1[PENDING_FIRST]
    C -- yes --> P2[PENDING_SECOND]
    P1 --> R1{Class rep action}
    R1 -- approve --> P2
    R1 -- reject --> RJ[REJECTED]
    R1 -- return --> RT[RETURNED]
    RT --> E[Student edits and resubmits] --> P1
    P2 --> R2{Advisor action}
    R2 -- approve --> AP[APPROVED<br/>counts in score]
    R2 -- reject --> RJ
    R2 -- return --> RT
    AP --> SC[Score recalculated<br/>on next ranking view]
```

## 4. Score calculation flow

```mermaid
flowchart TD
    A[Student + active term] --> B[Load base_score]
    A --> C[Load APPROVED applications<br/>with categories]
    C --> D[Group by category<br/>sum approved points]
    D --> E[cap = min sum, points_cap]
    E --> F[weighted = cap × weight]
    F --> G[Σ weighted]
    A --> H[Load deductions, Σ amount]
    B --> I[total = base + Σ weighted − Σ deductions]
    I --> J[BigDecimal scale 2 HALF_UP]
    J --> K[Rank by class and by major<br/>ties per D3]
```

## 5. Permission matrix (checked on the BACKEND for every endpoint)

| Action | STUDENT | CLASS_REP | ADVISOR | ADMIN |
|--------|:-------:|:---------:|:-------:|:-----:|
| Submit/edit own application | ✓ own | ✓ own | — | — |
| Download attachment | own apps | own class's apps | assigned classes' apps | all |
| First review | — | own class | — | — |
| Second review | — | — | assigned classes | — |
| Enter/import base scores & deductions | — | — | assigned classes | any class |
| Manage majors/classes/users/categories/terms | — | — | — | ✓ |
| View rankings | own class | own class | assigned classes | all |

Hiding a button in the UI is NOT security — every controller method checks the
ownership/class/assignment itself.
