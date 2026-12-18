# Defense Q&A Bank

The instructor opens RANDOM files — you must be able to explain each in one
or two sentences without reading. Practice these out loud (REVIEW-CHECKLIST
has the same rule).

## File-by-file talking points

| File | One-sentence explanation |
|------|--------------------------|
| `security/JwtAuthFilter.java` | Reads the Bearer token, verifies signature + expiry, puts username + `ROLE_x` into the SecurityContext — invalid token = anonymous. |
| `security/SecurityConfig.java` | Stateless chain: only `/api/auth/login` and `/api/health` public; 401/403 answered in our envelope; method security enabled. |
| `security/JwtUtil.java` | Creates/parses HS256 tokens, 24 h expiry, subject = username, role in a claim. |
| `service/ReviewService.java` | ALL review transitions + the D7 guard: one `UPDATE … WHERE status = <from>`; 0 rows = someone else won; history appended. |
| `service/ApplicationService.java` | Student side: submit → PENDING_FIRST (rep's own → PENDING_SECOND); edit only from RETURNED and clears `points_approved`. |
| `service/AttachmentService.java` | Upload rules (type/size/count), UUID rename on disk, permission-checked download (owner/rep/advisor/admin). |
| `service/ScoreService.java` | The formula, only APPROVED + active term; D3 ranking comparator; `scoreForStudent` scope check. |
| `service/AccessScope.java` | The ONE place answering "may this user touch this student's data" — used by applications, attachments, reviews, scores, exports. |
| `exception/GlobalExceptionHandler.java` | Every error in the envelope: business 200, validation 400, upload 400, access 403, unknown 500. |
| `controller/UserController.java` | ADMIN-only user management; no DELETE — users are disabled; self-disable refused (2604). |
| `mapper/CategoryMapper.java` | BaseMapper + one raw `@Select` counting applications per category (parameterized — no injection). |
| `common/ApiResponse.java` | The one response format D12. |

## Question bank with model answers

1. **Why BCrypt, and why the same error for wrong username and password?**
   One-way hash with salt; the login can't be reversed, only compared. The
   identical message stops an attacker probing which usernames exist.

2. **If an admin changes a user's role, when does it take effect — why?**
   At the next login. The JWT carries the role and lives 24 h; the server
   doesn't store sessions, so nothing re-reads the user row until a new
   token is issued.

3. **Two reps press Approve simultaneously — what happens in the DB?**
   Both UPDATEs carry `WHERE status = 'PENDING_FIRST'`; MySQL executes them
   one after the other; the second matches 0 rows → refused → history shows
   exactly one action.

4. **Why is CSRF disabled — when would that be dangerous?**
   We use a stateless Bearer token in a header, never a cookie, so a
   cross-site form can't carry our credential. With cookie sessions, CSRF
   must stay on.

5. **Why is the cap applied to the SUM, not each application? (D2)**
   The cap limits what a category may contribute overall; capping per
   application would let ten 5-point applications through a 10-point cap.

6. **What stops a student fetching another student's attachment?**
   `AttachmentService.requireDownloadPermission`: owner, class rep of that
   class, advisor of that class, or admin — everyone else gets 2402, the
   same as "not found" (no existence leak).

7. **Why are users disabled instead of deleted?**
   Their applications and review history reference the user row; deleting
   would orphan or cascade real records. Disabling keeps history and stops
   login (1002).

8. **Why does resubmission clear `points_approved`?**
   The new version must be re-reviewed; stale approved points would flow
   into the score of a version nobody approved.

9. **Why is the category name unique per term, not globally?**
   The same category (e.g. Volunteer Service) legitimately exists in
   different terms; the rule + the DB unique key are scoped by `term_id`.

10. **Walk me through the tie-break (D3).**
    Sort: total DESC → base DESC → deductions ASC → student number ASC;
    ranks are sequential 1, 2, 3 — no shared or skipped ranks.

11. **How does the Excel import report bad rows without failing the import?**
    Each row is validated (student exists in THIS class, value ranges);
    valid rows are applied, invalid ones collected as `"Row N: reason"` and
    returned in the result dialog.

12. **Where do caps and weights live and why?**
    In the `category` table, edited by ADMIN. The formula reads them from
    the DB so changing a rule never requires a code change.

13. **How do exports obey the one-response-format rule?**
    `ExportService` returns bytes after all scope checks pass; headers are
    set only on success — a denied export still answers with the envelope
    (that bug was found live and fixed, see the AI log).

## Live micro-modification practice (2–3 min each, no AI)

The rubric may ask for a small live change. Practice THESE with the app
running (edit → backend hot-restarts or rerun → show the change):

1. Change the D3 tie-break order in `ScoreService.rank()` (e.g. sort base
   before total) → reload Rankings.
2. Change a validation message in a DTO (e.g. `ApplicationRequest`) → submit
   bad input → new message appears.
3. Change the JWT expiry default in `application.yml` to 1 hour → login and
   decode the token on jwt.io to show the new `exp`.
4. Change a status label/color in `frontend/src/utils/status.js` → the tag
   changes immediately (Vite hot reload).
5. Raise the attachment limit from 5 to 6 in `AttachmentService` → the 6th
   upload now succeeds.

## Before the defense

- [ ] `git log --oneline` on GitHub shows per-stage commits across days
- [ ] README setup works from a cold start (schema + data + run)
- [ ] D1–D12 marked ✓ in `docs/01-er-diagram.md`
- [ ] AI usage log current (rubric section in the final report)
- [ ] Practice the whole script out loud at least twice
