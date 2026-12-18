# Student Comprehensive Evaluation & Conduct Credit Management System

10-day individual project (Topic 6, Advanced). Students submit bonus-point
applications with attachments; applications pass a two-level review
(class rep → advisor); the system computes total scores and rankings
by class and major.

## Tech stack

- Backend: Java 17, Spring Boot 3, Maven, Spring Security + JWT, BCrypt,
  MyBatis-Plus, Bean Validation, EasyExcel (stage 9)
- Frontend: Vue 3 (Composition API), JavaScript, Vite, Vue Router, Pinia,
  Axios, Element Plus
- Database: MySQL 8

## Project layout

```
backend/            Spring Boot app (port 8080)
frontend/           Vue 3 app (Vite dev server, port 5173, proxies /api -> 8080)
sql/schema.sql      Drops and creates the database (evaluation_db)
sql/data.sql        Seed data (test accounts, majors, classes, categories)
docs/               Design docs, plan, progress, AI usage log
```

## Prerequisites

| Tool | Version | Note |
|------|---------|------|
| JDK | 17+ | Developed on JDK 26; the build targets Java 17 bytecode (`--release 17`) |
| Maven | 3.9+ | Local copy installed at `~/bin/maven/bin/mvn` (or `apt install maven`) |
| Node.js | 18+ | For the frontend |
| MySQL | 8.x | Running locally |

## Database setup (once)

```bash
cd <this project folder>
sudo mysql < sql/schema.sql
sudo mysql < sql/data.sql
```

Then create a dedicated MySQL user for the app (so the backend does not run as root):

```bash
sudo mysql
```
```sql
CREATE USER IF NOT EXISTS 'evaluation'@'localhost' IDENTIFIED BY 'eval123';
GRANT ALL PRIVILEGES ON evaluation_db.* TO 'evaluation'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

> This project is actually developed with the local MySQL account `future`
> instead of a dedicated user. Either way works: just put your own account
> into `DB_USERNAME` / `DB_PASSWORD` below and skip this step.

## Run the backend

```bash
export DB_URL="jdbc:mysql://localhost:3306/evaluation_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true"
export DB_USERNAME=future            # your local MySQL account
export DB_PASSWORD=<your-password>   # keep real passwords out of git
~/bin/maven/bin/mvn -f backend/pom.xml spring-boot:run
```

Health check: `curl http://localhost:8080/api/health`
→ `{"code":0,"message":"ok","data":{"status":"UP","service":"evaluation-backend"}}`

Optional environment variables:

- `JWT_SECRET` — signing key for login tokens (must be at least 32 bytes;
  a dev-only default sits in application.yml — set a real one in any deployment)
- `JWT_EXPIRATION_HOURS` — token lifetime, default 24 (design decision D10)

Database passwords and keys always come from environment variables
(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`), never from files
that go into Git.

## API quick check

```bash
# log in (password 123456 for every seed account)
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
# → { "code":0, ..., "data": { "token": "...", "role": "ADMIN", ... } }

# who am I (use the token from the login answer)
curl -s http://localhost:8080/api/auth/me -H "Authorization: Bearer <token>"

# without a token, /me answers HTTP 401 in the same envelope
curl -s http://localhost:8080/api/auth/me
```

## Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 (dev server proxies `/api` to the backend on 8080).

## Test accounts (password for all: `123456`)

| Username | Role | Scope |
|----------|------|-------|
| admin | ADMIN | everything |
| advisor1 | ADVISOR | CS Class 1, CS Class 2 |
| advisor2 | ADVISOR | SE Class 1, SE Class 2 |
| rep1 | CLASS_REP | CS Class 1 |
| rep2 | CLASS_REP | SE Class 1 |
| stu1, stu2 | STUDENT | CS Class 1 |
| stu3 | STUDENT | SE Class 1 |
| stu4 | STUDENT | CS Class 2 |

## Tests

```bash
~/bin/maven/bin/mvn -f backend/pom.xml test
```

## Docs

- `docs/01-er-diagram.md` — database design + design decisions D1–D12
- `docs/02-workflows.md` — status machine, flows, permission matrix
- `docs/03-api-list.md` — API list
- `docs/04-wireframes.md` — UI sketches
- `docs/05-day-plan.md` — 10-day plan
- `docs/PROGRESS.md` — done / next / known problems
- `docs/AI_USAGE_LOG.md` — AI usage log (rubric requirement)
- `docs/SECURITY-CHECKLIST.md` — security pass: 16 rules + known limits
- `docs/10-final-report.md` — final report (incl. the rubric's AI-usage section)
- `docs/11-demo-script.md` — 5–8 min defense demo script
- `docs/12-defense-qa.md` — per-file talking points, Q&A bank, live micro-modification practice
- `docs/slides/defense-slides.pptx` — presentation slides (13 slides; regenerate: `cd docs/slides && npm install pptxgenjs && node gen-slides.mjs`)
