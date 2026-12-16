# Review Checklist (use before every checkpoint)

## Open the docs where diagrams render

- VS Code: open this folder, `Ctrl+Shift+V` on any `.md`; install
  "Markdown Preview Mermaid Support" to render diagrams.
- GitHub: renders Mermaid automatically once pushed.
- mermaid.live: paste any ` ```mermaid ` block.

## Doc-by-doc checks

### 01-er-diagram.md
- [ ] Every brief concept has a table (term, major, class, user, category,
      application, attachment, review_record, base_score, deduction).
- [ ] Score formula matches CLAUDE.md line by line.
- [ ] D1–D12 marked ✓ or changed — they are proposals, you decide.

### 02-workflows.md
- [ ] Redraw the state machine on paper from memory, then compare.
- [ ] Permission matrix checked row by row against CLAUDE.md roles.
- [ ] Trace one example end-to-end (submit → return → edit → approve → approve).

### 03-api-list.md
- [ ] Every "Required feature" maps to at least one endpoint.
- [ ] Every endpoint lists who may call it.

### 04-wireframes.md
- [ ] Each of the 4 roles has its screens; menus show only allowed items.

### 05-day-plan.md
- [ ] Checkpoints on Day 2, 5, 6, 8, 10 exactly as the rubric requires.
- [ ] A commit planned for every day.

### PROGRESS.md + AI_USAGE_LOG.md
- [ ] Present, honest, current.

## Practice out loud (this is the graded part)

Say in 1–2 sentences each, without reading:
1. What the 11 tables are and why review history is its own table.
2. Why exactly 5 statuses and 7 transitions.
3. Why caps/weights live in the DB, not in code.
4. How the formula handles two applications in one category (D2).

## Per-stage checklist (before each stage)

1. Read `docs/PROGRESS.md` (done / next / known problems).
2. Mentor lists files to create/change → I say OK.
3. Build + tests run, real output shown.
4. Mentor explains key code, gives 2 instructor questions.
5. Commit at the end of the day (never bulk commit).
6. Update PROGRESS.md + AI_USAGE_LOG.md.
