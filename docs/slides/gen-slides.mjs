import pptxgen from "pptxgenjs";

const pptx = new pptxgen();
pptx.layout = "LAYOUT_16x9"; // 10 x 5.625 in
pptx.author = "Future";
pptx.title = "Student Comprehensive Evaluation System — Defense";

const NAVY = "0F172A";
const BLUE = "2563EB";
const SKY = "EFF6FF";
const GREEN = "16A34A";
const AMBER = "D97706";
const RED = "DC2626";
const GRAY = "64748B";
const LIGHT = "F1F5F9";
const WHITE = "FFFFFF";
const FONT = "Arial";
const W = 10, H = 5.625;

let page = 0;

const footer = (s) => {
  s.addText("github.com/future59/School_project", { x: 0.4, y: H - 0.32, w: 4, h: 0.25, fontSize: 8, color: "94A3B8", fontFace: FONT });
  s.addText(String(page), { x: W - 0.8, y: H - 0.32, w: 0.4, h: 0.25, fontSize: 8, color: "94A3B8", align: "right", fontFace: FONT });
};

const header = (s, kicker, title, subtitle = "") => {
  s.addShape(pptx.ShapeType.rect, { x: 0.4, y: 0.45, w: 0.09, h: 0.62, fill: { color: BLUE } });
  s.addText(kicker, { x: 0.62, y: 0.34, w: 9, h: 0.26, fontSize: 10, bold: true, color: BLUE, charSpacing: 3, fontFace: FONT });
  s.addText(title, { x: 0.62, y: 0.56, w: 9, h: 0.5, fontSize: 25, bold: true, color: NAVY, fontFace: FONT });
  if (subtitle) s.addText(subtitle, { x: 0.62, y: 1.06, w: 9, h: 0.3, fontSize: 12, color: GRAY, fontFace: FONT });
};

const card = (s, x, y, w, h, emoji, title, body, accent = BLUE, opts = {}) => {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, rectRadius: 0.08, fill: { color: opts.fill || WHITE }, line: { color: "E2E8F0", width: 1 }, shadow: { type: "none" } });
  if (opts.topBar) s.addShape(pptx.ShapeType.rect, { x, y, w, h: 0.06, fill: { color: accent } });
  s.addText(emoji, { x: x + 0.14, y: y + 0.1, w: 0.5, h: 0.42, fontSize: 20, fontFace: FONT });
  s.addText(title, { x: x + 0.14, y: y + 0.5, w: w - 0.28, h: 0.3, fontSize: 12.5, bold: true, color: NAVY, fontFace: FONT });
  s.addText(body, { x: x + 0.14, y: y + 0.78, w: w - 0.28, h: h - 0.9, fontSize: 9.5, color: GRAY, valign: "top", fontFace: FONT, lineSpacing: 14 });
};

const bullets = (s, items, x, y, w, h, size = 12.5) => {
  const runs = [];
  for (const it of items) {
    runs.push({ text: it[0] ? it[0] + " — " : "", options: { bold: true, color: NAVY } });
    runs.push({ text: it[1], options: { color: GRAY } });
    runs.push({ text: "", options: { breakLine: true } });
  }
  s.addText(runs, { x, y, w, h, fontSize: size, valign: "top", fontFace: FONT, lineSpacing: 22 });
};

const arrow = (s, x, y, w, h, color = "94A3B8", dash = "solid", label = "") => {
  s.addShape(pptx.ShapeType.line, { x, y, w, h, line: { color, width: 1.5, endArrowType: "triangle", dashType: dash } });
  if (label) {
    s.addText(label, { x: x + w / 2 - 0.9, y: y + h / 2 - 0.18, w: 1.8, h: 0.3, fontSize: 8, color, align: "center", fill: { color: WHITE }, fontFace: FONT });
  }
};

const box = (s, x, y, w, h, text, fill, textColor = WHITE, size = 11) => {
  s.addText(text, { x, y, w, h, shape: pptx.ShapeType.roundRect, rectRadius: 0.06, fill: { color: fill }, align: "center", valign: "middle", fontSize: size, bold: true, color: textColor, fontFace: FONT, margin: 0.05 });
};

// ============ 1 · TITLE ============
{
  const s = pptx.addSlide(); page++;
  s.background = { color: NAVY };
  s.addShape(pptx.ShapeType.rect, { x: 0, y: 0, w: 10, h: 0.12, fill: { color: BLUE } });
  s.addText("🎓", { x: 0.7, y: 0.75, w: 1, h: 0.8, fontSize: 40, fontFace: FONT });
  s.addText("Student Comprehensive Evaluation\nand Conduct Credit Management System", { x: 0.7, y: 1.55, w: 8.6, h: 1.5, fontSize: 33, bold: true, color: WHITE, fontFace: FONT, lineSpacing: 44 });
  s.addText("10-Day Individual Project · Topic 6 (Advanced) · Live Defense", { x: 0.7, y: 3.15, w: 8.6, h: 0.4, fontSize: 14, color: "93C5FD", fontFace: FONT });
  const chips = ["Vue 3", "Spring Boot 3", "MySQL 8", "JWT", "EasyExcel", "ECharts"];
  let cx = 0.7;
  for (const c of chips) {
    const cw = 0.32 + c.length * 0.09;
    s.addText(c, { x: cx, y: 3.75, w: cw, h: 0.34, shape: pptx.ShapeType.roundRect, rectRadius: 0.17, fill: { color: "1E293B" }, line: { color: "334155", width: 1 }, align: "center", valign: "middle", fontSize: 10, color: "CBD5E1", fontFace: FONT });
    cx += cw + 0.15;
  }
  s.addText("github.com/future59/School_project", { x: 0.7, y: 5.0, w: 8.6, h: 0.3, fontSize: 11, color: "64748B", fontFace: FONT });
}

// ============ 2 · PROBLEM & SOLUTION ============
{
  const s = pptx.addSlide(); page++;
  header(s, "01 · OVERVIEW", "The problem & the solution");
  card(s, 0.4, 1.55, 4.4, 3.4, "❓", "Before this system", "Bonus points are claimed on paper: attachments get lost, two teachers may review the same form, scores are recalculated by hand, and students never see why they were rejected.", AMBER, { topBar: true });
  card(s, 5.2, 1.55, 4.4, 3.4, "✅", "What we built", "A full web workflow: online applications with attachments, a two-level review with immutable history, automatic scoring with database-driven rules, and rankings + Excel exports.", GREEN, { topBar: true });
  footer(s);
}

// ============ 3 · ROLES ============
{
  const s = pptx.addSlide(); page++;
  header(s, "02 · ROLES", "Four roles, backend-enforced", "Hiding a button is not security — every endpoint re-checks permissions.");
  card(s, 0.4, 1.55, 2.2, 2.9, "🎓", "STUDENT", "Submit, edit & resubmit applications with attachments; track status; own score breakdown.");
  card(s, 2.75, 1.55, 2.2, 2.9, "🗳", "CLASS REP", "Everything a student can, + first review of their OWN class only.");
  card(s, 5.1, 1.55, 2.2, 2.9, "📋", "ADVISOR", "Final review of assigned classes, batch approve, points, base scores & deductions.");
  card(s, 7.45, 1.55, 2.2, 2.9, "🛡", "ADMIN", "Majors, classes, users, roles, categories & rules; any class's data.", RED);
  footer(s);
}

// ============ 4 · TECH STACK ============
{
  const s = pptx.addSlide(); page++;
  header(s, "03 · STACK", "Technology stack");
  card(s, 0.4, 1.55, 3.0, 3.0, "☕", "Backend", "Java 17 · Spring Boot 3.5 · Spring Security + JWT (HS256) · BCrypt · MyBatis-Plus · Bean Validation · EasyExcel", BLUE, { topBar: true });
  card(s, 3.55, 1.55, 3.0, 3.0, "💻", "Frontend", "Vue 3 Composition API · Vite · Element Plus · Vue Router · Pinia · Axios · ECharts", GREEN, { topBar: true });
  card(s, 6.7, 1.55, 2.9, 3.0, "🗄", "Database & tests", "MySQL 8 — 11 tables, seed script with one account per role. 86 JUnit tests + live API suites.", AMBER, { topBar: true });
  footer(s);
}

// ============ 5 · ARCHITECTURE ============
{
  const s = pptx.addSlide(); page++;
  header(s, "04 · ARCHITECTURE", "Three tiers, stateless auth");
  box(s, 0.5, 1.5, 3.4, 1.0, "VUE 3 + VITE\nElement Plus · Router · Pinia · Axios", BLUE);
  box(s, 0.5, 3.2, 3.4, 1.0, "SPRING BOOT 3\nSecurityFilterChain → controller → service → mapper", NAVY);
  box(s, 0.5, 4.85, 3.4, 0.55, "MYSQL 8 · evaluation_db", GREEN);
  arrow(s, 2.2, 2.5, 0, 0.7, "94A3B8");
  arrow(s, 2.2, 4.2, 0, 0.65, "94A3B8");
  s.addText("/api", { x: 2.0, y: 2.6, w: 0.8, h: 0.25, fontSize: 8, color: "94A3B8", align: "right", fill: { color: WHITE }, fontFace: FONT });
  card(s, 4.6, 1.5, 5.0, 3.9, "🔐", "How login works", "", BLUE, { topBar: true, fill: SKY });
  bullets(s, [
    ["Login", "BCrypt check → JWT with username + role, 24 h expiry (D10)"],
    ["Every request", "Authorization: Bearer <token> — signature + expiry verified server-side"],
    ["Guard rails", "@PreAuthorize per endpoint, data scope re-checked in services"],
    ["Errors", "one {code, message, data} envelope — even for file downloads"],
  ], 4.75, 2.25, 4.7, 3.0, 11);
  footer(s);
}

// ============ 6 · DATABASE ============
{
  const s = pptx.addSlide(); page++;
  header(s, "05 · DATABASE", "11 tables, one active evaluation term", "Full ER diagram in docs/01-er-diagram.md — design decisions D1–D12.");
  card(s, 0.4, 1.55, 3.0, 3.3, "🏛️", "Organization", "evaluation_term\nmajor → class\nuser (role, class, BCrypt hash)\nclass.advisor_id / class_rep_id", BLUE, { topBar: true });
  card(s, 3.55, 1.55, 3.0, 3.3, "📄", "Workflow", "application (status, points)\nattachment (UUID name on disk)\nreview_record (insert-only history)", GREEN, { topBar: true });
  card(s, 6.7, 1.55, 2.9, 3.3, "🧮", "Scoring", "category (cap, weight — in the DB, never hard-coded)\nbase_score\ndeduction", AMBER, { topBar: true });
  footer(s);
}

// ============ 7 · STATE MACHINE ============
{
  const s = pptx.addSlide(); page++;
  header(s, "06 · WORKFLOW", "Review state machine", "ALL reviewer transitions live in one class: ReviewService.");
  box(s, 0.5, 1.55, 2.1, 0.7, "PENDING\nFIRST", "E2E8F0", NAVY, 11);
  box(s, 4.0, 1.55, 2.1, 0.7, "PENDING\nSECOND", "E2E8F0", NAVY, 11);
  box(s, 7.5, 1.55, 2.1, 0.7, "APPROVED", GREEN, WHITE, 11);
  arrow(s, 2.6, 1.9, 1.4, 0, BLUE, "solid");
  s.addText("rep approves", { x: 2.35, y: 1.5, w: 1.9, h: 0.3, fontSize: 9, color: BLUE, align: "center", fill: { color: WHITE }, fontFace: FONT });
  arrow(s, 6.1, 1.9, 1.4, 0, GREEN, "solid");
  s.addText("advisor approves + points", { x: 5.8, y: 1.5, w: 2.0, h: 0.3, fontSize: 9, color: GREEN, align: "center", fill: { color: WHITE }, fontFace: FONT });

  box(s, 1.0, 3.5, 2.2, 0.7, "REJECTED", RED, WHITE, 11);
  box(s, 4.8, 3.5, 2.2, 0.7, "RETURNED", AMBER, WHITE, 11);
  arrow(s, 1.55, 2.25, 0.3, 1.25, RED, "solid");
  s.addText("rep reject", { x: 0.35, y: 2.55, w: 1.2, h: 0.3, fontSize: 9, color: RED, align: "center", fill: { color: WHITE }, fontFace: FONT });
  arrow(s, 5.05, 2.25, 0.3, 1.25, AMBER, "solid");
  s.addText("rep return", { x: 5.4, y: 2.55, w: 1.3, h: 0.3, fontSize: 9, color: AMBER, align: "center", fill: { color: WHITE }, fontFace: FONT });

  s.addText("from rep reject · advisor reject", { x: 0.7, y: 4.25, w: 2.8, h: 0.3, fontSize: 9, color: GRAY, align: "center", fontFace: FONT });
  s.addText("from rep return · advisor return\n⤴ student edits → resubmit → initial status (points_approved cleared)", { x: 4.3, y: 4.25, w: 3.6, h: 0.55, fontSize: 9, color: GRAY, align: "center", fontFace: FONT, lineSpacing: 12 });

  s.addText("✱ A class rep's OWN application skips first review: starts at PENDING_SECOND.\n🔒 D7 double-review guard: conditional UPDATE — a second reviewer matches 0 rows and is refused; every action is appended to review_record.", { x: 0.4, y: 4.72, w: 9.2, h: 0.5, fontSize: 9.5, color: GRAY, fontFace: FONT, lineSpacing: 13, italic: true });
  footer(s);
}

// ============ 8 · SCORING ============
{
  const s = pptx.addSlide(); page++;
  header(s, "07 · SCORING", "One formula, deterministic rankings");
  s.addText("total  =  base score  +  Σ  min( Σ approved points, cap ) × weight  −  deductions", { x: 0.4, y: 1.5, w: 9.2, h: 0.75, shape: pptx.ShapeType.roundRect, rectRadius: 0.08, fill: { color: SKY }, line: { color: "BFDBFE", width: 1 }, align: "center", valign: "middle", fontSize: 17, bold: true, color: BLUE, fontFace: FONT });
  card(s, 0.4, 2.55, 4.4, 2.3, "📐", "The rules", "", BLUE, { topBar: true });
  bullets(s, [
    ["D2", "cap applies to the SUM per category, not each application"],
    ["D6", "only APPROVED applications of the ACTIVE term count"],
    ["D11", "BigDecimal everywhere, scale 2, HALF_UP"],
  ], 0.55, 3.3, 4.1, 1.5, 11);
  card(s, 5.2, 2.55, 4.4, 2.3, "🏆", "Ranking tie-break (D3)", "", AMBER, { topBar: true });
  bullets(s, [
    ["Order", "total desc → base desc → deductions asc → student no asc"],
    ["Ranks", "sequential 1, 2, 3 — no shared, no skipped ranks"],
  ], 5.35, 3.3, 4.1, 1.5, 11);
  s.addText("Live example:  88.00 + ( min(4,10)×0.5 + min(10,15)×1.0 ) − 2.00  =  98.00", { x: 0.4, y: 4.95, w: 9.2, h: 0.4, fontSize: 12.5, color: GREEN, bold: true, align: "center", fontFace: FONT });
  footer(s);
}

// ============ 9 · SECURITY ============
{
  const s = pptx.addSlide(); page++;
  header(s, "08 · SECURITY", "16 rules, each enforced & verified", "Full audit: docs/SECURITY-CHECKLIST.md");
  card(s, 0.4, 1.55, 3.0, 1.6, "🔑", "Auth", "Stateless JWT, BCrypt hashes, no hash ever returned, same error for wrong user/password.", BLUE, { topBar: true });
  card(s, 3.55, 1.55, 3.0, 1.6, "🎯", "Data scope", "AccessScope in ONE class: rep → own class, advisor → assigned classes; ownership checks everywhere.", GREEN, { topBar: true });
  card(s, 6.7, 1.55, 2.9, 1.6, "⛔", "Race safety", "D7 conditional UPDATE: two people cannot process the same application.", AMBER, { topBar: true });
  card(s, 0.4, 3.35, 3.0, 1.6, "📎", "Files", "PDF/JPG/PNG, ≤5 MB, ≤5 per app, UUID rename on disk, permission check before download.", RED, { topBar: true });
  card(s, 3.55, 3.35, 3.0, 1.6, "🧱", "Robustness", "One error envelope incl. downloads, no existence leaks, input validation, no SQL injection.", NAVY, { topBar: true });
  card(s, 6.7, 3.35, 2.9, 1.6, "🚪", "No lockout", "Users are disabled, never deleted; nobody can disable their OWN account (2604).", GREEN, { topBar: true });
  footer(s);
}

// ============ 10 · TESTING ============
{
  const s = pptx.addSlide(); page++;
  header(s, "09 · TESTING", "86 automated tests, all green", "Plus a live curl+MySQL suite after every stage.");
  s.addChart(pptx.ChartType.bar, [
    { name: "tests", labels: ["Reviews & transitions", "Domain & validation", "Permissions & security", "Excel import/export", "Attachments & files", "Scoring & rankings"], values: [21, 31, 7, 10, 9, 8] },
  ], {
    x: 0.4, y: 1.5, w: 5.6, h: 3.6,
    barDir: "bar", barGapWidthPct: 60,
    chartColors: [BLUE],
    dataLabelColor: NAVY, dataLabelFontSize: 10, dataLabelPosition: "outEnd",
    catAxisLabelColor: GRAY, catAxisLabelFontSize: 9, catAxisLineShow: false, catGridLine: { style: "none" },
    valAxisHidden: true, valGridLine: { style: "none" }, showLegend: false, showTitle: false,
  });
  card(s, 6.3, 1.5, 3.3, 3.6, "🧪", "How it's tested", "", GREEN, { topBar: true, fill: SKY });
  bullets(s, [
    ["Transitions", "every status change + the double-review race (12)"],
    ["Permissions", "real security chain: login → JWT → 403 envelope (5)"],
    ["Scoring", "sum-then-cap, HALF_UP, base + deductions, D3 order (8)"],
    ["Excel", "REAL .xlsx round-trips for import and export (10)"],
  ], 6.45, 2.25, 3.0, 2.8, 10);
  footer(s);
}

// ============ 11 · DEMO FLOW ============
{
  const s = pptx.addSlide(); page++;
  header(s, "10 · LIVE DEMO", "End to end in five steps");
  const steps = [
    ["1", "Student submits", "stu1 files an application with a PNG attachment → PENDING_FIRST", BLUE],
    ["2", "Class rep reviews", "rep1 sees only their own class → approves → PENDING_SECOND", GREEN],
    ["3", "Advisor decides", "advisor1 approves with points / rejects / returns; batch approve", AMBER],
    ["4", "Scores update", "stu1 sees the live status, history timeline and the 98.00 breakdown", NAVY],
    ["5", "Data & exports", "Base scores + deductions (manual & Excel import) · rankings · Excel exports", RED],
  ];
  let sx = 0.4;
  for (const [n, t, b, c] of steps) {
    s.addShape(pptx.ShapeType.ellipse, { x: sx + 0.63, y: 1.5, w: 0.5, h: 0.5, fill: { color: c } });
    s.addText(n, { x: sx + 0.63, y: 1.5, w: 0.5, h: 0.5, align: "center", valign: "middle", fontSize: 15, bold: true, color: WHITE, fontFace: FONT });
    s.addText(t, { x: sx, y: 2.15, w: 1.76, h: 0.32, fontSize: 11.5, bold: true, color: NAVY, align: "center", fontFace: FONT });
    s.addText(b, { x: sx, y: 2.48, w: 1.76, h: 1.0, fontSize: 8.5, color: GRAY, align: "center", fontFace: FONT, lineSpacing: 12 });
    sx += 1.86;
  }
  s.addText("Edge cases an instructor can ask for live: 401/403 · double review · duplicate names · invalid input · 6th attachment · disabled login.", { x: 0.4, y: 4.55, w: 9.2, h: 0.4, fontSize: 11.5, color: NAVY, bold: true, align: "center", fontFace: FONT });
  footer(s);
}

// ============ 12 · PROCESS & AI ============
{
  const s = pptx.addSlide(); page++;
  header(s, "11 · PROCESS", "Steady commits, honest AI usage");
  card(s, 0.4, 1.55, 4.4, 3.4, "📅", "Engineering process", "", GREEN, { topBar: true });
  bullets(s, [
    ["One stage per commit", "per-stage commits across all days — no bulk dumping (on GitHub)"],
    ["Docs first", "ER diagram, workflows, API list, wireframes, day plan (Day 2 review)"],
    ["MVP early", "submit → review → approve → score worked by Day 5"],
  ], 0.55, 2.3, 4.1, 2.5, 11);
  card(s, 5.2, 1.55, 4.4, 3.4, "🤖", "AI usage — logged", "", AMBER, { topBar: true });
  bullets(s, [
    ["Tool", "Claude Code as mentor/pair programmer, all modules"],
    ["11 bugs it introduced", "ALL found by build/tests/live suites and fixed — full table in the report"],
    ["Ownership", "every line built, run and explained before each commit"],
  ], 5.35, 2.3, 4.1, 2.5, 11);
  footer(s);
}

// ============ 13 · THANKS ============
{
  const s = pptx.addSlide(); page++;
  s.background = { color: NAVY };
  s.addShape(pptx.ShapeType.rect, { x: 0, y: H - 0.12, w: 10, h: 0.12, fill: { color: BLUE } });
  s.addText("Thank you — questions welcome", { x: 0.8, y: 2.1, w: 8.4, h: 0.9, fontSize: 34, bold: true, color: WHITE, align: "center", fontFace: FONT });
  s.addText("86 tests green · reproducible setup in README.md · repo: github.com/future59/School_project", { x: 0.8, y: 3.3, w: 8.4, h: 0.4, fontSize: 13, color: "93C5FD", align: "center", fontFace: FONT });
}

await pptx.writeFile({ fileName: "/home/future/Desktop/software project/docs/slides/defense-slides.pptx" });
console.log("slides written:", page);
