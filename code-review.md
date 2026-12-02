# Code Review — SCRUM-193

## 1. Review Summary & Verdict

**Verdict: Approved with conditions (focused CR-05 follow-up; user approval pending)**

This is a focused read-only follow-up of the supplemental CR-05 working-tree change only. The new package-private opener preserves the original Java NIO default, and the added test injects `AccessDeniedException` through `syncDirectory` and verifies the translation retains the original cause. CR-05 is resolved. This does not constitute full verification, browser smoke, dependency scanning, or approval of this review.

| Severity | Count | Open | Accepted | Resolved |
|---|---:|---:|---:|---:|
| Critical | 1 | 0 | 0 | 1 |
| High | 1 | 0 | 0 | 1 |
| Medium | 3 | 0 | 1 | 2 |
| Low | 0 | 0 | 0 | 0 |
| **Total** | **5** | **0** | **1** | **4** |

Counts include prior findings retained for context. CR-03 remains deferred/accepted pending browser evidence; no Critical or High finding remains open. This follow-up reviews only CR-05 and does not re-review unrelated prior findings.

## 2. Scope

- **Review date:** 2026-12-02
- **Repository:** `Durgaprasad-Cheerla/github_capstone`
- **Branch:** `github_capstone_execution`
- **HEAD:** `0c9bb57be0017e4e8481df24e1021f4c18ed741e` (`0c9bb57`)
- **Reviewed context:** working tree at HEAD with uncommitted supplemental CR-05 changes in `ReadingShelfIo.java`, `ReadingShelfIoTest.java`, `impl-plan.md`, and this review; unrelated orchestrator workflow-state file also modified
- **Prior review superseded:** 2026-11-24, commit `7b45a9bcaa4378bdc2b7bdfb5979ce345e689857`
- **Requirements/design inputs:** `requirements.md`, `architecture.md`, `design-review.md`, `impl-plan.md`, `.github/standards/TechStack.md`
- **Focused files reviewed:**
  - `src/main/java/org/example/reading/persistence/ReadingShelfIo.java`
  - `src/test/java/org/example/reading/persistence/ReadingShelfIoTest.java`
  - `impl-plan.md` supplemental CR-05 entry
- **Targeted test evidence:** `impl-plan.md` records `.\\mvnw.cmd -Dtest=ReadingShelfIoTest test` as passing 1/1 with no failures/errors; this focused review did not rerun it.
- **Runtime/evidence limitation:** No full verification, browser smoke, or dependency scan is claimed.

## 3. Checklist Results

| Area | Result | Reason |
|---|---|---|
| Correctness | Pass | The public no-argument constructor still opens the directory with `FileChannel.open(directory, StandardOpenOption.READ)`; `syncDirectory` invokes that opener and retains the existing force/translation behavior. |
| Security | Pass | The seam adds no external input, logging, secret handling, or dependency; no broader security re-review was performed. |
| Error Handling | Pass | The injected `AccessDeniedException` thrown during resource initialization is caught and translated to `UnsupportedOperationException` with the original exception as cause. |
| Test Coverage | Pass | `ReadingShelfIoTest` injects the exception into the actual `NioReadingShelfIo.syncDirectory` path and asserts both translated type and cause identity. |
| Code Clarity | Pass | The package-private functional interface and package-private constructor narrowly scope test injection; the default is explicit. |
| DRY | Pass | The lambda preserves the existing single `FileChannel.open` operation without duplicated production paths. |
| Dependency Safety | Findings | No dependency changed. Alert status remains unknown; no vulnerability conclusion or dependency scan is claimed. |

## 4. Findings Register

| ID | File and line | Requirement IDs | Category | Severity | Status |
|---|---|---|---|---|---|
| CR-01 | `ReadingShelfIo.java:84-93`; `JsonReadingShelfPersistence.java:157-171`; `JsonReadingShelfPersistenceTest.java:185-202` | FR-06, NFR-02 | Durability / correctness | Critical | Resolved |
| CR-02 | `src/main/java/org/example/App.java:9-31`; `src/test/java/org/example/AppTest.java:31-72` | FR-07, NFR-02 | Startup / error handling | High | Resolved |
| CR-03 | `README.md:50-64`; `BrowserContractIntegrationTest.java` | NFR-03 | Test Coverage / responsiveness | Medium | Accepted/Deferred |
| CR-04 | `src/main/resources/web/app.js:220-229` | FR-05, FR-06, NFR-02 | UI warning handling | Medium | Resolved |
| CR-05 | `ReadingShelfIo.java:41-49,95-107`; `ReadingShelfIoTest.java:13-29` | NFR-02 | Test Coverage | Medium | Resolved |

## 5. Finding Details

### CR-01 — Windows directory sync is now classified as platform-limited success

- **Resolution:** Resolved by commit `0c9bb57`.
- **Evidence:** `ReadingShelfIo.java:84-93` opens the parent directory for `READ`, synchronizes it, and catches `AccessDeniedException`, translating it to `UnsupportedOperationException`. The exception cause is not secret-bearing and retains the platform-specific detail locally.
- **Evidence:** `JsonReadingShelfPersistence.java:157-171` performs directory synchronization only after temporary-file flush and atomic replacement in the preceding flow. Unsupported operation returns `PLATFORM_LIMITED_DURABILITY`; `IOException` or runtime synchronization failure sets `failClosed = true` and throws `PERSISTENCE_ERROR`.
- **Evidence:** `ShelfService.java:98-104` and `ShelfService.java:160-166` expose `"PLATFORM_LIMITED_DURABILITY"` only after `saveWithResult` succeeds. `ReadingShelfHandler.java:126-131` and `ReadingShelfHandler.java:178-183` include `durabilityWarning` on successful create/status responses.
- **Regression evidence:** `JsonReadingShelfPersistenceTest.java:185-202` verifies the persistence class returns limited durability and does not fail closed when `syncDirectory` throws unsupported operation.
- **Residual limitation:** Direct `AccessDeniedException` translation coverage was added and is tracked under CR-05; no new residual defect identified in this follow-up.

### CR-02 — Startup failures have a failing process exit status

- **Resolution:** Resolved from the prior review; unchanged by commit `0c9bb57`.

### CR-03 — Responsive browser smoke is not evidenced

- **Problem:** The README/manual contract exists, but no browser-smoke result is recorded.
- **Risk:** NFR-03 may remain unmet through clipping or unusable controls.
- **Status:** Deferred/accepted pending browser evidence. No browser smoke is claimed in this review.

### CR-04 — Create/status actions expose the limited-durability warning

- **Resolution:** Resolved from the prior review; unchanged by commit `0c9bb57`.

### CR-05 — Direct `AccessDeniedException` translation coverage

- **Resolution:** Resolved by the supplemental CR-05 working-tree change; re-reviewed 2026-12-02.
- **Evidence — production default:** `ReadingShelfIo.java:40-49` retains a public no-argument constructor whose opener delegates to `FileChannel.open(directory, StandardOpenOption.READ)`, the same NIO operation and option used before the seam. The package-private injected constructor null-checks its opener.
- **Evidence — translation path:** `ReadingShelfIo.java:95-107` calls the opener inside the try-with-resources statement and catches `AccessDeniedException`, wrapping it in `UnsupportedOperationException` as the cause. Exceptions during resource initialization are covered by this catch.
- **Evidence — regression test:** `ReadingShelfIoTest.java:13-29` constructs the package-private implementation with an opener that throws a specific `AccessDeniedException`, invokes `syncDirectory`, and asserts the resulting type and exact cause identity. This exercises the implementation catch/translation path, not a mocked downstream persistence interface.
- **Targeted test:** `impl-plan.md:246-259` records `.\\mvnw.cmd -Dtest=ReadingShelfIoTest test` as passing 1/1; this result was not independently rerun during the review.
- **Remaining defect:** None identified for CR-05.

## 6. Requirement Coverage

| Requirement | Focused code trace | Test/evidence trace | Status |
|---|---|---|---|
| FR-05 | Create/status handlers map durability warnings safely | Existing handler/UI contracts | Pass / CR-04 resolved |
| FR-06 | Flush, atomic replacement, directory sync, limited result | Existing persistence test evidence; this follow-up is limited to the CR-05 seam | Prior status unchanged; CR-05 resolved |
| FR-07 | `App` startup/exit behavior | Prior `AppTest` evidence | Resolved; unchanged |
| NFR-02 | Unsupported versus operational sync failure, fail-closed state | `ReadingShelfIoTest.java:13-29` directly covers AccessDenied translation; broader prior evidence unchanged | CR-05 resolved; no full verification claimed |
| NFR-03 | Responsive UI assets and manual viewport contract | No browser smoke recorded | CR-03 deferred |

## 7. Dependency Safety Report

No `pom.xml` or dependency changed in commit `0c9bb57`. The prior dependency report remains current only insofar as versions are approved/pinned; the actual alert status is unknown.

| Dependency or plugin | Version | Approved | Pinned | Known vulnerability status |
|---|---|---|---|---|
| `com.fasterxml.jackson.core:jackson-databind` | 2.22.4 | Yes | Yes | Unknown; no alert report supplied |
| `org.junit.jupiter:junit-jupiter` | 5.14.4 | Yes | Yes | Unknown; no alert report supplied |
| `org.mockito:mockito-core` | 5.24.0 | Yes | Yes | Unknown; no alert report supplied |
| `org.mockito:mockito-junit-jupiter` | 5.24.0 | Yes | Yes | Unknown; no alert report supplied |
| `maven-compiler-plugin` | 3.15.0 | Yes | Yes | Unknown; no alert report supplied |
| `maven-surefire-plugin` | 3.6.1 | Yes | Yes | Unknown; no alert report supplied |
| `exec-maven-plugin` | 3.5.0 | Yes | Yes | Unknown; no alert report supplied |

No dependency scan or Dependabot result is claimed.

## 8. Remediation Plan

This follow-up does not make or imply approval of the overall review. CR-05's supplemental implementation is recorded Done in `impl-plan.md` and the review finds it resolved.

| Finding | Decision | Owner | Route order |
|---|---|---|---|
| CR-01 | Resolved by commit `0c9bb57` | Implementation complete | Closed |
| CR-02 | Resolved from prior re-review | Implementation complete | Closed |
| CR-03 | Deferred pending browser evidence; unchanged | User/browser tester | Deferred — Medium |
| CR-04 | Resolved from prior re-review | Implementation complete | Closed |
| CR-05 | Resolved by supplemental change and this focused review | Implementation complete | Closed |

## 9. Accepted Findings

CR-03 remains deferred/accepted because no browser smoke result is available; it is not represented as a resolved functional defect. CR-05 is resolved, not accepted. Dependency alert status remains unknown and no scan is claimed.

## 10. Open Questions

1. Will browser smoke evidence be supplied later for NFR-03, or should CR-03 remain deferred?
2. What is the current dependency alert status for the pinned dependencies/plugins?
3. Does the user approve this focused review?

## 11. Approval Gate

**Approval status:** Pending explicit user approval of this focused review.

This focused follow-up finds CR-05 **resolved**; its default opener preserves the prior NIO behavior, and its test exercises the catch/translation path including cause retention. No Critical or High finding remains open based on the prior review record. CR-03 remains a deferred Medium browser-smoke limitation, dependency alert status remains unknown, and neither full verification nor user approval is claimed. **Handoff status: not handed off / not marked Ready for Verification pending explicit user approval of this review.**
