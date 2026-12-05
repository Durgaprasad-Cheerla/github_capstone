# Implementation Plan — SCRUM-240

> Enhancement: **Dashboard Status Filters + Counts (To Read / Reading / Finished / All)**  
> Source: SCRUM-193  
> Primary delivery item: **SCRUM-240** (Task)  
> Subtasks: SCRUM-241, SCRUM-242, SCRUM-243

## Context
- **APP_NAME:** github_capstone
- **REPO_URL:** https://github.com/Durgaprasad-Cheerla/github_capstone
- **BASE_BRANCH:** github_capstone_execution
- **TECH_STACK:** Java 17, Maven, JDK `HttpServer`, Jackson, JUnit 5, Mockito, plain HTML/CSS/JS
- **APP_URL:** UNKNOWN (to be defined during build; standards target `http://127.0.0.1:8080/`)
- **DATA_STORE:** UNKNOWN (baseline feature requires local persistence; enhancement is UI-level)

## User Story
As a reader, I want to filter my dashboard by book status and see counts per status so that I can quickly understand and manage my reading progress.

## Acceptance Criteria (from Jira)
- **AC1:** Dashboard shows All / To Read / Reading / Finished filters, each with numeric count.
- **AC2:** Selecting a status filter shows only matching books without full page reload.
- **AC3:** Switching filters updates immediately; selected filter is visually indicated.
- **AC4:** If selected filter has zero matches, show status-specific empty-state message.
- **AC5:** After adding a book, counts update immediately and book appears in correct views.
- **AC6:** After updating a book’s status, counts update immediately and book moves to correct views without reload.
- **AC7:** With All selected, add/status change keeps list visible and reflects current data.

---

# STAGE 1: Implementation Roadmap

## 1.1 Overview
This plan implements the **dashboard-only enhancement** requested in SCRUM-240: client-side filtering by reading status plus per-status counts and empty states, updating instantly after add/status changes.

**Important dependency note:** The repository currently contains only a Java “Hello World” (`org.example.App`) and no web server, API, UI, or persistence. Therefore, SCRUM-240 cannot be delivered in isolation; it depends on baseline capabilities from SCRUM-193 (dashboard UI, add book, update status, persistence). Those baseline tasks are included here as **enabling milestones**.

## 1.2 Phases & Milestones
**Phase A — Foundations (server + persistence + UI skeleton)**
- Milestone A1: Local web server serves static UI and JSON API (loopback-only)
- Milestone A2: Persistent book repository (JSON file) with validation + error handling

**Phase B — Baseline dashboard behaviors (SCRUM-193 enablers)**
- Milestone B1: Dashboard loads and lists books
- Milestone B2: Add book + update status end-to-end (no reload)

**Phase C — Enhancement behaviors (SCRUM-240)**
- Milestone C1: Filters + counts UI (AC1–AC3)
- Milestone C2: Empty states per filter (AC4)
- Milestone C3: Dynamic updates after add/status change (AC5–AC7)

## 1.3 Critical Path
1) Web server + API + persistence must exist before any filter/count UI is meaningful.
2) The frontend must have a consistent in-memory representation of “all books” to compute counts and filter views.

---

# STAGE 2: Technical Implementation Breakdown

## 2.1 Proposed architecture (within approved stack)
- **HTTP server:** JDK `com.sun.net.httpserver.HttpServer`, bound to `127.0.0.1`.
- **Static assets:** served from `src/main/resources/web/`.
- **API:** simple JSON endpoints for listing, creating, and updating status.
- **Persistence:** JSON file storage using Jackson `ObjectMapper`.
- **Configurability:** port and data file path configurable via command-line args and/or system properties so tests can inject ephemeral port and temp path.

### Data model (baseline + needed for SCRUM-240)
A `Book` requires:
- `id` (string; generated UUID) — needed to update status reliably
- `title` (non-blank)
- `author` (non-blank)
- `status` enum: `TO_READ`, `READING`, `FINISHED`
- timestamps optional (not required; omit unless necessary)

**Rationale:** the source ticket does not specify uniqueness; generating an `id` avoids collisions and enables safe status updates.

### Persistence format/location
- Runtime data path default: `data/books.json` (relative to repo/workdir) — aligns with existing `.gitignore` which ignores `/data/`.
- File format: JSON array or an envelope object (e.g., `{ "books": [...] }`).
- Explicit handling:
  - missing file => treat as empty shelf
  - malformed JSON => show clear error and fail requests safely
  - unwritable path => return error to UI; do not claim saved

## 2.2 Story: SCRUM-240 — Dashboard status filters with per-status counts

### Technical summary
Implement UI controls (tabs/buttons) for **All / To Read / Reading / Finished** that:
- show counts per status and total
- filter the list instantly client-side (no full reload)
- show empty-state messages for selected filter
- update counts and visible list after create/update operations

### Affected components / likely files
**New / updated (expected):**
- `src/main/resources/web/index.html`
- `src/main/resources/web/app.js`
- `src/main/resources/web/styles.css`
- `src/main/java/...` server handlers (API + static)
- `src/test/java/...` unit + integration tests

**Note:** exact package names will follow current `org.example` root unless design changes during Architecture.

### Data model changes
No additional persistence fields beyond baseline. Enhancement relies on `status` values and stable `id`.

### Implementation order (mapped to Jira subtasks)
1. **SCRUM-241:** Implement filter controls + counts rendering + active state.
2. **SCRUM-242:** Implement per-filter empty-state messaging.
3. **SCRUM-243:** Ensure add/status change flows trigger refresh of in-memory list, re-render counts + filtered list.

### Risks
- Without baseline API/UI, enhancement cannot be validated.
- Status string mapping between backend enum and UI labels must be consistent.

## 2.3 Enabling work (required to make SCRUM-240 testable)
Because SCRUM-240 is a UI enhancement, the plan includes enabling capabilities typically belonging to SCRUM-193:
- Local server, static file serving
- Books API (list/create/update-status)
- Persistence repository
- Minimal dashboard rendering

## 2.4 Repo hygiene / config checks
- `.gitignore` already ignores `/data/` (good). Ensure runtime data uses that folder.
- `.github/dependabot.yml` exists (good).

---

# STAGE 3: Git Strategy and Workflow

## 3.1 Branching
- **Plan branch (this PR):** `docs/SCRUM-240-implementation-plan`
- **Feature branch (for implementation stage; do not create now):**
  - `feature/SCRUM-240-dashboard-status-filters-counts`

## 3.2 Commit conventions
Use:
- `docs(SCRUM-240): add implementation plan`
- For implementation later: `feat(SCRUM-240): ...`, `test(SCRUM-240): ...`, `fix(SCRUM-240): ...`

## 3.3 PR conventions
- Title: `[SCRUM-240] Implementation Plan`
- PR must include:
  - link to Jira SCRUM-240
  - scope statement: enhancement + enabling work assumptions
  - review checklist (below)

### Review checklist
- [ ] Plan covers AC1–AC7
- [ ] No unapproved dependencies/frameworks
- [ ] Data path is outside `src/` and gitignored
- [ ] Tests use ephemeral port + temp storage path
- [ ] App binds to `127.0.0.1` only

---

# STAGE 4: Testing Strategy

## 4.1 Unit tests (JUnit 5 + Mockito)
- Validate status filtering/counting logic as pure functions in JS (lightweight) and/or as Java helpers if any server-side mapping exists.
- Java unit tests for:
  - `Book` validation (title/author non-blank)
  - repository load/save error handling (malformed JSON, unwritable path)

## 4.2 Integration tests (*IntegrationTest.java)
- Start the server on an **ephemeral port** bound to loopback.
- Use a **temporary directory** for `dataPath`.
- Validate:
  - `GET /api/books` returns books
  - `POST /api/books` creates and persists
  - `PATCH /api/books/{id}/status` updates and persists

## 4.3 E2E tests (optional; profile `e2e`)
- Selenium WebDriver (approved exception) with JUnit 5.
- Run only in Maven profile `e2e`.
- Each test starts the app with ephemeral port + temp data path.

**Note:** Only add Selenium profile if requested/approved for this capstone stage; otherwise rely on integration tests plus manual browser verification.

## 4.4 Local test execution
- `./mvnw test` (unit + integration)
- If `e2e` profile added later: `./mvnw -Pe2e test`

---

# STAGE 5: Risk Assessment

| ID | Severity | Probability | Risk | Impact | Mitigation |
|---|---|---:|---|---|---|
| R1 | High | High | SCRUM-240 depends on missing baseline web app features | Enhancement cannot be demonstrated or tested | Implement enabling milestones A/B first (server, API, persistence, basic dashboard) |
| R2 | Medium | Medium | Ambiguous uniqueness/duplicates in SCRUM-193 | Status updates may target wrong book | Use generated UUID `id` for each book; allow duplicates of title/author |
| R3 | Medium | Medium | Persistence file corruption / malformed JSON | App may fail to load books | Explicit load error handling; return clear UI message |
| R4 | Medium | Low | Port conflicts on 8080 | App fails to start | Bind explicitly to `127.0.0.1`; on bind failure, log and exit with non-zero |
| R5 | Medium | Medium | Frontend/backend status mapping mismatch | Filtering and counts wrong | Define canonical status values in API; UI maps labels to those values |
| R6 | Low | Medium | UI empty states overlooked in edge cases | AC4 fails | Dedicated rendering path + tests/fixtures |

**NEEDS APPROVAL items:**
- None identified for this plan. (Selenium/JaCoCo are approved exceptions, but not required; if added later, keep `test` scope and document in build config.)

---

# STAGE 6: Executive Summary

## Scope & deliverables
- Add dashboard **status filters + counts** and **empty-state messaging**, updating instantly after add/status changes (SCRUM-240 / SCRUM-241–243).
- Deliver enabling baseline plumbing to make the enhancement runnable and verifiable (local server, API, persistence, minimal dashboard).

## Success criteria
- AC1–AC7 met in local browser without full reload.
- Data persists across restarts (baseline prerequisite).
- Tests cover key API and persistence behavior using ephemeral ports and temporary data paths.

## Next steps
- Architecture & design stages must define exact endpoints, configuration knobs (port/dataPath), and UI rendering approach.
- Implementation proceeds on `feature/SCRUM-240-dashboard-status-filters-counts` following the dependency order.
