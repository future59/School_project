# API List

All endpoints under `/api`. Response envelope: `{ code, message, data }` (D12).
Auth: `Authorization: Bearer <JWT>`. Every endpoint re-checks role AND data
ownership/class assignment on the backend.

## Auth

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| POST | /api/auth/login | public | Login, returns JWT + user info + role |
| GET | /api/auth/me | logged in | Current user profile |

## Admin — terms, majors, classes

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET/POST | /api/admin/terms | ADMIN | List / create evaluation terms |
| PUT | /api/admin/terms/{id} | ADMIN | Edit a term |
| POST | /api/admin/terms/{id}/activate | ADMIN | Set the active term |
| GET/POST | /api/admin/majors | ADMIN | List / create majors |
| PUT/DELETE | /api/admin/majors/{id} | ADMIN | Edit / delete a major |
| GET/POST | /api/admin/classes | ADMIN | List (filter by major) / create classes |
| PUT/DELETE | /api/admin/classes/{id} | ADMIN | Edit / delete a class |
| PUT | /api/admin/classes/{id}/advisor | ADMIN | Assign advisor |
| PUT | /api/admin/classes/{id}/class-rep | ADMIN | Assign class rep |

## Admin — users, categories

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | /api/admin/users | ADMIN | List (filter role/class) |
| POST | /api/admin/users | ADMIN | Create user |
| PUT | /api/admin/users/{id} | ADMIN | Edit user |
| DELETE | /api/admin/users/{id} | ADMIN | Delete user (refused if referenced) |
| PUT | /api/admin/users/{id}/reset-password | ADMIN | Reset password |
| PUT | /api/admin/users/{id}/enabled | ADMIN | Enable / disable login |
| GET/POST | /api/admin/categories?termId= | ADMIN | List / create categories (cap, weight) |
| PUT/DELETE | /api/admin/categories/{id} | ADMIN | Edit / delete a category |

## Student — applications & attachments

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | /api/applications/my?status= | STUDENT+ | My applications with live status |
| POST | /api/applications | STUDENT+ | Submit (multipart: fields + attachments) |
| PUT | /api/applications/{id} | STUDENT+ | Edit own application — only when RETURNED |
| GET | /api/applications/{id} | STUDENT+ | Detail incl. history (owner / reviewer / admin) |
| GET | /api/attachments/{id}/download | owner / reviewer / admin | Download (permission-checked) |

## Review

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | /api/review/first/pending | CLASS_REP | PENDING_FIRST apps of own class |
| GET | /api/review/second/pending | ADVISOR | PENDING_SECOND apps of assigned classes |
| POST | /api/review/{applicationId} | CLASS_REP / ADVISOR | Body `{action: APPROVE\|REJECT\|RETURN, comment}` |
| POST | /api/review/batch | ADVISOR | Batch approve `{applicationIds, comment}` |
| GET | /api/review/{applicationId}/history | owner / reviewer / admin | Full review_record history |

## Scores, deductions, rankings, export

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | /api/scores/my?termId= | STUDENT+ | Own itemized breakdown |
| GET | /api/scores/class/{classId}?termId= | rep of class / advisor / admin | Class score table |
| POST | /api/scores/base | ADVISOR / ADMIN | Enter/edit base score `{studentId, termId, score}` |
| POST | /api/scores/import | ADVISOR / ADMIN | Excel import of base scores |
| POST | /api/deductions/import | ADVISOR / ADMIN | Excel import of deductions |
| POST | /api/deductions | ADVISOR / ADMIN | Enter a deduction `{studentId, termId, amount, reason}` |
| DELETE | /api/deductions/{id} | ADVISOR / ADMIN | Remove a deduction (own classes only) |
| GET | /api/rankings/class/{classId}?termId= | rep / advisor / admin | Class ranking |
| GET | /api/rankings/major/{majorId}?termId= | advisor / admin | Major ranking |
| GET | /api/export/class/{classId}?termId= | rep / advisor / admin | Class ranking sheet (.xlsx, EasyExcel) |
| GET | /api/export/student/{studentId}?termId= | self / advisor / admin | Individual report (.xlsx) |

Count: ~40 endpoints. Controllers grouped: AuthController, AdminController
(terms/majors/classes), UserController, CategoryController, ApplicationController,
AttachmentController, ReviewController, ScoreController, RankingController,
ExportController. All business logic in services; mappers only do SQL (MyBatis-Plus).
