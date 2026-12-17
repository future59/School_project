# Security Checklist (Stage 10 pass, 2026-12-17)

One row per rule: where it is enforced and how it was checked. Defense material —
be able to explain every row without reading it.

| # | Rule | Where it is enforced | How it was checked |
|---|------|----------------------|--------------------|
| 1 | Every endpoint checks permissions on the BACKEND ("hiding a button is not security") | `@PreAuthorize` per controller + service-level scope checks (`AccessScope`, ownership checks in ApplicationService/AttachmentService) | `SecurityPermissionTest` runs the REAL security chain (login → JWT → @PreAuthorize → 403 envelope) for admin/student/rep/anonymous; live curl 403s in every stage |
| 2 | Students only touch their own records | `ApplicationService` (submit/get/update check `studentId == user.id`), `AttachmentService` (upload/delete owner-only) | Unit tests (`get_byStranger_throws`, `update_otherStudentsApplication_throws`, `delete_byNonOwner_throws`) + live 2402 checks |
| 3 | Reviewers only see their own class / assigned classes | `AccessScope.isClassRepOfStudent` / `isAdvisorOfStudentClass` — the ONE place, used by applications, attachments, reviews, scores, exports | `ReviewServiceTest` (rep/advisor other-class → 2503/2603) + live queue isolation (rep2/advisor2 empty queues) |
| 4 | Two people cannot process the same application twice (D7) | `ReviewService.applyTransition`: one conditional `UPDATE … WHERE id = ? AND status = <from>`; 0 rows → 2505 | `firstReview_race_secondReviewerIsRefused` unit test + live re-review → 2501 |
| 5 | Passwords never stored or returned in plain text | BCrypt (strength 10) on create/reset; DTOs have no hash field; entity hash never serialized | `AuthServiceTest` uses the real seed hash; `UserServiceTest.create_success_hashesPassword…` asserts hash ≠ plain and verifies |
| 6 | Passwords/keys come from environment variables, never Git | `DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET` via `${ENV:default}` in application.yml; `.env` and `uploads/` in .gitignore | README documents it; repo content reviewed — only a marked dev-only JWT default is present |
| 7 | Attachment rules: PDF/JPG/PNG, ≤ 5 MB, ≤ 5 files, renamed on disk (D8) | `AttachmentService` (content type + extension, size, count; `stored_name = UUID + ext`) + multipart limits in application.yml | `AttachmentServiceTest` (wrong type, too many, random-name-on-disk) + live 2407/2408/400 |
| 8 | Permission check BEFORE download | `AttachmentService.requireDownloadPermission`: owner, class rep of the class, advisor of the class, admin | Unit tests (stranger denied; rep/advisor allowed) + live download denial → 2402 |
| 9 | No path traversal on files | stored name is server-generated (UUID), never the client filename; download path is `uploadDir + storedName` | code review; filenames verified in DB (UUID pattern) |
| 10 | One response format + global handler | `ApiResponse` + `GlobalExceptionHandler` (business 200, validation 400, upload 400, access 403, unexpected 500); 401/403 from the security chain in the same envelope | Every live suite asserts envelope codes; `HealthControllerTest` checks 401 envelope |
| 11 | Never leak which usernames/applications exist | Same "not found / wrong password" message for both cases (2402 / 1001) | `AuthServiceTest.login_unknownUser_throws`, live checks |
| 12 | No SQL injection | MyBatis-Plus parameterized wrappers everywhere; the one raw `@Select` uses `#{categoryId}` | code review |
| 13 | No mass assignment | Request DTOs with Bean Validation; fields mapped explicitly in services | code review; validation errors live (400s) |
| 14 | Input validation on every request | `@Valid` + `@NotBlank/@NotNull/@Size/@Digits/@DecimalMin/@DecimalMax` | live 400s per stage; validation handler unit-tested via live suites |
| 15 | No account lockout | NEW in Stage 10: nobody can disable their own account (`UserService.update` → 2604); users are disabled, never deleted | `UserServiceTest.update_disablingOwnAccount_throws` + live check |
| 16 | Stateless JWT: CSRF disabled is SAFE | No cookies/sessions; token in `Authorization` header only; 24 h expiry (D10) | defense explanation; JwtUtilTest covers tamper/expiry/wrong-key |

## Known limits (honest, if asked)

- Login has no rate limiting / lockout on repeated wrong passwords (course scope).
- `JWT_SECRET` has a dev-only default in application.yml — fine locally, must be an
  environment variable in any real deployment.
- Files are checked by declared content type + extension, not by magic bytes.
  (A stronger check would read the file header — possible follow-up.)
- No HTTPS locally; a real deployment sits behind Vercel-style TLS termination.
