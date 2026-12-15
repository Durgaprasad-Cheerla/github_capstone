# Verification Report — SCRUM-193

## 1. Verification Summary & Verdict

**Verdict: Passed with accepted exceptions — explicitly approved by the user on 2026-12-02.**

The required clean Maven verification passed: 76 tests, with no failures, errors, or skips. The isolated Windows HTTP smoke passed, including a create response with `PLATFORM_LIMITED_DURABILITY`. CR-05 is resolved and its new deterministic test passed. NFR-03 remains the previously accepted/deferred browser-smoke exception; no browser smoke is claimed.

On 2026-12-02, the user explicitly accepted the document status and task/approval metadata as historical metadata and directed continuation under the report’s documented exceptions. The reviewed SDLC documents nevertheless retain stale or contradictory approval/task-status statements (details in Sections 7 and 9); these are preserved as user-accepted historical-metadata exceptions, not as clean document checks.

The Maven verification and HTTP evidence remain passing. NFR-03/CR-03 has no browser run and remains deferred/accepted. The dependency scan is unavailable, with no clean-scan claim. No source or other project document was changed during this revision.

## 2. Environment

- **Date:** 2026-12-02
- **Operating system:** Windows 11, 64-bit, amd64
- **Shell:** Windows PowerShell
- **`java -version`:** `java version "18.0.1.1"` (2022-04-22); Java(TM) SE Runtime Environment build `18.0.1.1+2-6`.
- **Maven Wrapper:** Apache Maven 3.9.9 (`8e8579a9e76f7d015ee5ec7bfcdc97d260186937`)
- **Maven build runtime:** Java 17.0.12, Oracle Corporation; compiler target is Java 17 (`release 17`).
- **Revision context:** HEAD `0c9bb57` (`fix(persistence): handle Windows directory sync as limited durability`); supplemental CR-05 production/test changes are uncommitted in the worktree.

## 3. Build & Test Results

**Exact command run from the repository root:**

```powershell
.\mvnw.cmd clean verify
```

- **Exit code:** `0`
- **Build result:** `BUILD SUCCESS`
- **Exact Surefire summary:**

```text
[INFO] Tests run: 76, Failures: 0, Errors: 0, Skipped: 0
```

Surefire class totals (all passed; zero failures, errors, and skips):

| Test class | Tests |
|---|---:|
| `org.example.AppTest` | 4 |
| `org.example.reading.config.ReadingShelfConfigTest` | 6 |
| `org.example.reading.http.BrowserContractIntegrationTest` | 3 |
| `org.example.reading.http.ReadingShelfHandlerTest` | 9 |
| `org.example.reading.http.ReadingShelfHttpServerIntegrationTest` | 3 |
| `org.example.reading.http.ReadingShelfIntegrationTest` | 6 |
| `org.example.reading.persistence.JsonReadingShelfPersistenceIntegrationTest` | 7 |
| `org.example.reading.persistence.JsonReadingShelfPersistenceTest` | 15 |
| `org.example.reading.persistence.ReadingShelfIoTest` | 1 |
| `org.example.reading.service.ShelfServiceTest` | 12 |
| `org.example.reading.shelf.BookTest` | 5 |
| `org.example.reading.shelf.ReadingStatusTest` | 5 |

`ReadingShelfIoTest` is the additional deterministic CR-05 test; it passed in the full clean run. **Failing tests:** None.

## 4. Requirement Coverage Matrix

| Requirement | Passing verification evidence | Result |
|---|---|---|
| FR-01 — Create a book | `BookTest.createsBookWithAllValues`, `BookTest.rejectsBlankTitleAndAuthor`; `ShelfServiceTest.createReportsSeparateFieldErrors`, `createSavesAndCommits`; `ReadingShelfHandlerTest.createValidation`, `createBook`; `ReadingShelfIntegrationTest.apiCreateListStatusDuplicateAndValidation`; local HTTP create returned 201 | Covered / Pass |
| FR-02 — Display complete inventory | `ReadingShelfHandlerTest.getInventory`; `ReadingShelfIntegrationTest.apiCreateListStatusDuplicateAndValidation`; local `GET /api/books` returned 200 | Covered / Pass |
| FR-03 — Change a book's status | `ReadingStatusTest.representsDirectTransitions`; `ShelfServiceTest.allStatusTransitionsAndReversalsWork`; `ReadingShelfHandlerTest.changeStatus`; `ReadingShelfIntegrationTest.apiCreateListStatusDuplicateAndValidation` | Covered / Pass |
| FR-04 — Prevent duplicate inventory entries | `ShelfServiceTest.duplicateMatchingIsExactAndIgnoresStatus`; `ReadingShelfHandlerTest.duplicate`; `ReadingShelfIntegrationTest.apiCreateListStatusDuplicateAndValidation` | Covered / Pass |
| FR-05 — Provide action feedback | `ShelfServiceTest.createReportsSeparateFieldErrors`; `ReadingShelfHandlerTest.createValidation`, `createBook`, `changeStatus`; `BrowserContractIntegrationTest.javaScriptContractProvidesActionsAndFeedback` | Covered / Pass |
| FR-06 — Persist inventory and status changes | `JsonReadingShelfPersistenceTest.saveAndLoadRoundTrip`, `supportedDirectorySyncReturnsFullDurability`, `unsupportedDirectorySyncReturnsLimitedSuccess`, `accessDeniedDirectorySyncReturnsLimitedSuccess`; `JsonReadingShelfPersistenceIntegrationTest.temporarySaveAndLoadStayIsolated`; `ReadingShelfIntegrationTest.inventoryPersistsAcrossRestart` | Covered / Pass |
| FR-07 — Start and access locally | `AppTest.serverStartupRemainsNonblocking`; `ReadingShelfHttpServerIntegrationTest.startsAndServesInventoryFromTemporaryPath`; `ReadingShelfIntegrationTest.startsEphemeralLoopbackServerWithTemporaryData`; README command/URL; actual loopback HTTP smoke | Covered / Pass |
| NFR-01 — Local-only network binding | `ReadingShelfIntegrationTest.startsEphemeralLoopbackServerWithTemporaryData`; `ReadingShelfHttpServerIntegrationTest.startsAndServesInventoryFromTemporaryPath`; live listener on `127.0.0.1:8080` only | Covered / Pass |
| NFR-02 — Explicit persistence-error reporting | `JsonReadingShelfPersistenceTest` malformed/unreadable/flush/replacement/sync tests; `JsonReadingShelfPersistenceIntegrationTest` malformed/unreadable/unwritable/flush/replacement/post-sync tests; `ReadingShelfIoTest.accessDeniedDirectorySyncIsReportedAsUnsupported`; full suite passed | Covered / Pass |
| NFR-03 — Responsive browser interface | `BrowserContractIntegrationTest.cssContractIsResponsive` checks static CSS contract only. Required actual wide/narrow browser interactions and layout inspection were not run. | **Not Covered — previously accepted/deferred exception** |
| NFR-04 — Isolated automated tests | `JsonReadingShelfPersistenceIntegrationTest.temporarySaveAndLoadStayIsolated`; `ReadingShelfIntegrationTest.startsEphemeralLoopbackServerWithTemporaryData`; `ReadingShelfHttpServerIntegrationTest.startsAndServesInventoryFromTemporaryPath`; tests use temporary paths and ephemeral ports | Covered / Pass |

## 5. Integration Test Results

The suite exercised ephemeral loopback HTTP server startup; static assets and API flows for create/list/status/duplicate/validation; persistence across restart; malformed, unreadable, unwritable, flush, replacement, and directory-sync behavior; occupied-port failure; and startup failure handling.

Persistence and server integration tests use JUnit temporary directories, injected temporary paths and ephemeral ports, and injected Java I/O test doubles. The deterministic CR-05 test injects `AccessDeniedException` into the directory opener and verifies its translation and preserved cause. No external service or real credential was used by tests.

## 6. Local Run & Smoke Check

- **README startup command:** `.\mvnw.cmd compile exec:java`
- **README URL:** `http://127.0.0.1:8080/`
- **Actual isolated startup command:** `.\mvnw.cmd "-Dreading.shelf.data.path=C:\Users\DURGAP~1\AppData\Local\Temp\scrum-193-verification-20261202\reading-shelf.json" compile exec:java`
- **Actual HTTP/browser check:** HTTP-only check performed with Windows PowerShell `Invoke-WebRequest -UseBasicParsing`. `GET /` returned **200** (`text/html; charset=UTF-8`); `GET /api/books` returned **200** with `{"books":[]}`; `POST /api/books` returned **201** and `durabilityWarning:"PLATFORM_LIMITED_DURABILITY"`. The live listener address was **127.0.0.1** only. The temporary data directory was removed and the listener was stopped after the check; the repository-default runtime file retained its pre-existing 2026-11-25 timestamp.
- **Browser smoke:** **Not performed.** No actual browser rendering or 1280×800 / 375×667 interaction check is claimed. HTTP results do not verify responsive layout or browser usability.

## 7. Document Quality Results

### `requirements.md`

- **Structure — Pass:** Overview, story, FRs, NFRs, edge cases, out-of-scope, and open questions are present.
- **Completeness — Pass:** No unresolved placeholder; “Not Found” is explicitly part of the requirements' architecture-decision handoff.
- **Traceability — Pass:** FR-01–FR-07 and NFR-01–NFR-04 are defined and sourced.
- **Consistency — Pass:** Requirement IDs match the architecture and plan coverage matrices.
- **Status/open questions — Pass:** Requirements state that no questions remain.
- **Local application — Pass:** README supplies the required startup command and URL.

### `architecture.md`

- **Structure — Pass:** System, traceability, diagram, component, interface, flow, stack, error/security, risk, and change-log sections are present.
- **Completeness — Pass:** No unresolved placeholder or architecture open question was found.
- **Traceability — Pass:** FR-01–FR-07 and NFR-01–NFR-04 appear in the architecture matrix.
- **Consistency — Pass:** Components and approved technology choices correspond to the codebase and `TechStack.md`.
- **Status accuracy — Accepted historical-metadata exception:** Line 3 still says “Draft — awaiting explicit user approval,” although the architecture has subsequent design review, implementation, and verification evidence. The artifact does not document the disposition of that gate. The user's 2026-12-02 decision accepts this as historical metadata; it is not recorded as a clean status-accuracy check.
- **Open questions — Pass:** Section 9 says none identified.
- **Local application — Pass:** Loopback, startup, URL, persistence, and smoke requirements are specified.

### `design-review.md`

- **Structure — Pass:** Summary, scope, findings, decisions, mitigations, risks, change actions, re-review, and approval gate are present.
- **Completeness — Pass:** No unresolved placeholder found.
- **Traceability — Pass:** F-01–F-05 and their requirement references are recorded.
- **Consistency — Pass:** The CR-01 durability design and persistence contracts align with the implementation and passing tests.
- **Status accuracy — Accepted historical-metadata exception:** Section 11, line 152, says approval is still awaited and “No planning handoff has been made,” although the implementation plan and implementation are now present. This gate/handoff state is stale or unexplained. The user's 2026-12-02 decision accepts this as historical metadata, not as a clean status-accuracy check.
- **Open items — Accepted historical-metadata exception:** The approval/handoff statement is not reconciled with the subsequent completed stages. The metadata inconsistency is accepted as historical rather than revised.
- **Local application — Pass:** The document specifies the browser viewport matrix; this is a design contract, not evidence that the matrix was run.

### `impl-plan.md`

- **Structure — Pass:** Overview, dependency graph, task summary/details, risks, and coverage matrix are present.
- **Completeness — Pass:** No unresolved placeholder found; supplemental CR-05 entry includes implementation and test evidence.
- **Traceability — Pass:** FR-01–FR-07 and NFR-01–NFR-04 are mapped to tasks; CR-05 maps to NFR-02.
- **Consistency — Accepted historical-metadata exception:** The task summary marks T-02 Done, but Section 5, line 262, marks T-02 open. The header, line 3, still says draft/no implementation work, inconsistent with the completed tasks and supplemental CR-05 implementation. The user's 2026-12-02 decision accepts these as historical metadata, not as clean consistency checks.
- **Status accuracy — Accepted historical-metadata exception:** T-12 is marked Done while its acceptance criterion includes running the two-viewport browser smoke; no such run is evidenced and CR-03/NFR-03 is accepted/deferred. The plan should distinguish completed documentation from the deferred manual check. It remains accepted historical metadata under the user's explicit 2026-12-02 decision.
- **Open items — Accepted historical-metadata exception:** The stale draft/open-task statements conflict with the current completed verification state. This inconsistency is accepted as historical metadata, not corrected.
- **Local application — Pass:** README startup command and URL are correctly specified and were used for the isolated smoke.

### `code-review.md`

- **Structure — Pass:** Summary, scope, checklist, findings, coverage, dependency report, remediation, accepted findings, questions, and approval gate are present.
- **Completeness — Pass:** CR-05 evidence and the supplemental test are described; no unresolved placeholder found.
- **Traceability — Pass:** CR-01–CR-05 map to source, test, and requirement references.
- **Consistency — Pass:** CR-05 is marked resolved, matching the passing `ReadingShelfIoTest`; CR-03 is recorded deferred.
- **Status accuracy — Accepted historical-metadata exception:** The user explicitly approved the focused CR-05 review for this verification, but lines 141–143 still say approval is pending, user approval is not claimed, and handoff is not ready. The user's 2026-12-02 decision accepts this stale approval metadata as historical, not as a clean status-accuracy check.
- **Open items — Accepted historical-metadata exception:** The approval question in Section 10 is answered by the user's current instruction but remains listed as open. The CR-03 deferral is already accepted; its unresolved browser evidence is accurately described as deferred. The stale open-item wording is accepted as historical metadata.
- **Dependency status — Pass:** The document does not claim a clean vulnerability scan; alert status is stated unknown.

## 8. Dependency Scan Results

**Not Run — no vulnerability scan was available.** The authorized GitHub CLI was authenticated, but querying `repos/Durgaprasad-Cheerla/github_capstone/dependabot/alerts` returned HTTP 403 with “Dependabot alerts are disabled for this repository” (and the API response also indicated the current token lacks `admin:repo_hook`). No current vulnerability status can therefore be established. Maven build/resolution is not a vulnerability scan.

## 9. Failures & Remediation

| Finding | Cause / evidence | Disposition |
|---|---|---|
| Architecture approval status | `architecture.md:3` retains the draft/awaiting-approval status despite subsequent downstream work. | Accepted historical metadata; no correction action requested. |
| Design-review handoff status | `design-review.md:152` says no planning handoff was made despite the later implementation plan and implementation. | Accepted historical metadata; no correction action requested. |
| Implementation-plan status accuracy | `impl-plan.md:3,262,272`: draft/no implementation, T-02 contradictory status, and T-12 marked Done despite deferred actual browser smoke. | Accepted historical metadata; no correction action requested. |
| Code-review approval metadata | `code-review.md:141–143` contradicts the user's explicit approval of the focused CR-05 review. | Accepted historical metadata; no correction action requested. CR-05 remains resolved. |
| NFR-03 / CR-03 actual browser evidence | No real browser viewport run was performed. | Accepted/deferred exception; no correction action requested. |
| Dependency alert status | Dependabot alerts are disabled; no independent approved scan was run. | Unavailable/not clean; no independent vulnerability status established. |

The build and tests have no failures. By the user's explicit 2026-12-02 decision, the four historical approval/task-status metadata inconsistencies are accepted exceptions, not clean document checks and not blockers requiring document edits. CR-03/NFR-03 remains a browser-smoke exception, and dependency alert status remains unavailable. No code change is indicated by this verification.

## 10. Accepted Exceptions

- **CR-03 / NFR-03 browser smoke:** Previously accepted/deferred by the user. No actual 1280×800 or 375×667 browser smoke is claimed; only the static responsive CSS contract and HTTP checks passed. Browser evidence remains future work.
- **Dependency alerts:** Not accepted as clean; repository Dependabot alert status is unavailable because alerts are disabled.
- **Historical document metadata:** Accepted by the user's explicit 2026-12-02 decision as historical metadata. This exception covers stale/contradictory approval or task-status statements in `architecture.md`, `design-review.md`, `impl-plan.md`, and `code-review.md`. It does not make those status checks pass or authorize editing the documents.

## 11. Open Questions

No open questions.
