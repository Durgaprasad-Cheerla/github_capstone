# Claude Code Brief — SCRUM-240

## 1) Goal
Implement **SCRUM-240: Dashboard status filters with per-status counts** for the Personal Reading Shelf Manager.

This enhancement adds dashboard filter controls (**All / To Read / Reading / Finished**) with counts, filter-specific empty-state messages, and immediate UI updates after adding a book or changing status — **without a full page reload**.

### User story
As a reader, I want to filter my dashboard by book status and see counts per status so that I can quickly understand and manage my reading progress.

### Acceptance Criteria
- **AC1:** Given the dashboard is loaded, when the user views the filter controls, then the UI displays All, To Read, Reading, and Finished filters, each showing a numeric count of books in that status (All shows total).
- **AC2:** Given at least one book exists, when the user selects a status filter (To Read/Reading/Finished), then only books with that selected status are shown in the list without a full page reload.
- **AC3:** Given the user switches between filters, when the selection changes, then the visible list updates immediately to match the selected status and the selected filter is visually indicated.
- **AC4:** Given the selected filter has zero matching books, when the list is rendered, then the dashboard shows a clear empty-state message specific to that status (e.g., “No books in Reading yet”).
- **AC5:** Given the user adds a new book with an initial status, when the add succeeds, then the counts update immediately and the book appears in the correct filtered view(s).
- **AC6:** Given the user changes a book’s status, when the update succeeds, then the counts update immediately and the book moves to the appropriate filtered view(s) without requiring a page reload.
- **AC7:** Given the All filter is selected, when any status changes or a book is added, then the list remains visible (not blank) and reflects the current data set.

## 2) Implementation plan summary (from approved plan PR)
Plan PR: https://github.com/Durgaprasad-Cheerla/github_capstone/pull/14

Phases & milestones:
- **Phase A (Foundations):** Add loopback-only JDK `HttpServer`, serve static assets from `src/main/resources/web/`, and create JSON persistence using Jackson to a gitignored runtime file under `/data/`.
- **Phase B (Baseline enablers):** Minimal dashboard to list books + ability to add a book and update status (needed so SCRUM-240 can be tested at all).
- **Phase C (SCRUM-240 enhancement):**
  1) **SCRUM-241:** UI filter controls (All/To Read/Reading/Finished), active-state styling, counts rendering
  2) **SCRUM-242:** Per-filter empty-state messaging
  3) **SCRUM-243:** Dynamic updates after add/status change to refresh counts + filtered list without reload

Implementation order:
- Implement Phase A → Phase B → Phase C in sequence.
- Inside Phase C: **SCRUM-241 → SCRUM-242 → SCRUM-243**.

Expected affected files/folders:
- UI:
  - `src/main/resources/web/index.html`
  - `src/main/resources/web/app.js`
  - `src/main/resources/web/styles.css`
- Java server/API + persistence: under `src/main/java/...` (currently only `src/main/java/org/example/App.java` exists)

Data model (baseline enabler needed by SCRUM-240):
- `Book` must include stable `id` (UUID), `title`, `author`, `status` enum (`TO_READ|READING|FINISHED`).

## 3) Existing project structure and conventions (from current repo)
- Build: Maven `pom.xml`
  - Java release: 17
  - `exec-maven-plugin` 3.5.0 runs main class from property: `<app.mainClass>org.example.App</app.mainClass>`
- Current entry point:
  - `src/main/java/org/example/App.java` prints `Hello World!`
- Tests:
  - `src/test/java/org/example/AppTest.java` exists
- No server, UI assets, or persistence yet.

## 4) Files to create or change
### Create (expected)
- `src/main/resources/web/index.html`
- `src/main/resources/web/app.js`
- `src/main/resources/web/styles.css`

### Update
- `src/main/java/org/example/App.java` (becomes server entry point)

### Create (expected Java packages/classes)
> Use packages rooted at `org.example` to match the existing code.

- `src/main/java/org/example/config/AppConfig.java`
- `src/main/java/org/example/http/HttpServerBootstrap.java`
- `src/main/java/org/example/http/StaticFileHandler.java`
- `src/main/java/org/example/http/BooksHandler.java`
- `src/main/java/org/example/http/BookStatusHandler.java`
- `src/main/java/org/example/http/JsonSupport.java`
- `src/main/java/org/example/http/ErrorResponse.java`
- `src/main/java/org/example/domain/Book.java`
- `src/main/java/org/example/domain/BookStatus.java`
- `src/main/java/org/example/service/BookService.java`
- `src/main/java/org/example/service/ValidationException.java`
- `src/main/java/org/example/service/NotFoundException.java`
- `src/main/java/org/example/persistence/BookRepository.java`
- `src/main/java/org/example/persistence/FileBookRepository.java`
- `src/main/java/org/example/persistence/JsonFileStore.java`

Notes:
- Exact names can vary slightly, but keep responsibilities and contracts the same.

## 5) Design (embed and follow exactly)

### 5.1 Architecture & HLD summary
Local single-user web app.
- Java 17 **JDK HttpServer** binds to **127.0.0.1** only.
- Serves static UI from `src/main/resources/web/`.
- Exposes small JSON API for books.
- Persists data locally as JSON using Jackson to a file in a gitignored data directory.
- UI performs **client-side filtering** and derives counts from the in-memory book list for instant toggling.

Mermaid (logical architecture):
```mermaid
flowchart LR
  B[Browser UI\nHTML/CSS/JS\nindex.html + app.js] -->|fetch JSON| S[HttpServer\nRouting + Handlers]
  S --> A[Application Services\nBookService]
  A --> R[Repository\nBookRepository]
  R --> P[Persistence\nJsonFileStore\nJackson]
  P --> F[(books.json\nlocal file)]

  S -->|serve| W[Static Web Assets\n/resources/web]
```

### 5.2 Entry point
- **Entry point class:** `org.example.App` (must remain aligned with `pom.xml` property `app.mainClass`).
- `App.main` reads config, constructs dependencies, starts the server.

### 5.3 Configuration (port and data path)
- Host: **hardcoded** to `127.0.0.1`.
- Port: system property `app.port` (default `8080`).
- Data directory: system property `app.dataDir` (default `data` relative to working directory).
- Data file path: `${app.dataDir}/books.json`.

Default URL:
- `http://127.0.0.1:${app.port}/`

### 5.4 Data location and .gitignore
- Runtime data directory: `./data/`
- Runtime data file: `./data/books.json`
- `.gitignore` already contains:
  - `/data/`

### 5.5 Endpoints (requests, responses, status codes)
All API responses use `Content-Type: application/json`.

#### GET /api/books
Purpose: list all books.
- Response **200**: JSON array
  - `[{"id":"uuid","title":"...","author":"...","status":"TO_READ|READING|FINISHED"}]`

#### POST /api/books
Purpose: create a book.
- Request body:
  - `{ "title": "...", "author": "...", "status": "TO_READ|READING|FINISHED" }`
- Response **201**: created book JSON
- Response **400** (validation):
  - `{ "error": "VALIDATION", "message": "...", "fieldErrors": { "title": "...", "author": "...", "status": "..." } }`
- Response **500** (persistence/server error):
  - `{ "error": "PERSISTENCE", "message": "..." }`

#### PUT /api/books/{id}/status
Purpose: update status for an existing book.
- Request body:
  - `{ "status": "TO_READ|READING|FINISHED" }`
- Response **200**: updated book JSON
- Response **400** (validation): same as above
- Response **404**:
  - `{ "error": "NOT_FOUND", "message": "Book not found" }`
- Response **500**:
  - `{ "error": "PERSISTENCE", "message": "..." }`

Static assets:
- `GET /` serves `index.html`
- `GET /app.js` serves JS
- `GET /styles.css` serves CSS

### 5.6 Data model
#### BookStatus
Enum:
- `TO_READ`
- `READING`
- `FINISHED`

#### Book
Fields:
- `UUID id` (generated on create)
- `String title`
- `String author`
- `BookStatus status`

Notes:
- Allow duplicates of title/author; uniqueness is by `id`.

### 5.7 Concurrency and consistency
- HttpServer may process requests concurrently.
- Repository/file writes must be thread-safe:
  - Use a single lock (or `ReentrantReadWriteLock`) to serialize any sequence that reads + modifies + writes.
- File writes must be atomic:
  - Write to temp file in same directory then move/replace to target.

### 5.8 Validation and error handling
- Validate required fields for create:
  - `title` non-blank
  - `author` non-blank
  - `status` is valid enum
- Validate status update:
  - `status` is valid enum
- If `id` does not exist on status update:
  - return 404 NOT_FOUND
- On persistence errors:
  - return 500 with PERSISTENCE error

### 5.9 Startup failure behavior (must be explicit)
If any startup prerequisite fails, the app must:
1) print a clear message indicating failure and relevant details (port/path), and
2) exit without claiming the server is running.

Handle:
- Port in use / bind failure
- Data directory cannot be created
- Data file unreadable
- Data file malformed JSON
- Data file unwritable

### 5.10 Mermaid diagrams
Class diagram:
```mermaid
classDiagram
  class App {
    +main(String[] args)
  }

  class HttpServerBootstrap {
    +start(AppConfig config, BookService service)
  }

  class BookService {
    +List~Book~ list()
    +Book create(CreateBookRequest req)
    +Book updateStatus(UUID id, UpdateStatusRequest req)
  }

  class BookRepository {
    <<interface>>
    +List~Book~ loadAll()
    +List~Book~ saveAll(List~Book~ books)
  }

  class FileBookRepository {
    -ReentrantReadWriteLock lock
    -JsonFileStore store
    +List~Book~ loadAll()
    +List~Book~ saveAll(List~Book~ books)
  }

  class JsonFileStore {
    -ObjectMapper mapper
    -Path path
    +List~Book~ read()
    +void write(List~Book~ books)
  }

  class Book {
    +UUID id
    +String title
    +String author
    +BookStatus status
  }

  class BookStatus {
    <<enum>>
    TO_READ
    READING
    FINISHED
  }

  App --> HttpServerBootstrap
  HttpServerBootstrap --> BookService
  BookService --> BookRepository
  FileBookRepository ..|> BookRepository
  FileBookRepository --> JsonFileStore
```

Sequence diagram (status update + UI refresh):
```mermaid
sequenceDiagram
  participant UI as Browser UI (app.js)
  participant API as HttpServer API
  participant SVC as BookService
  participant REPO as FileBookRepository
  participant FS as JsonFileStore

  UI->>API: PUT /api/books/{id}/status {status}
  API->>SVC: updateStatus(id, status)
  SVC->>REPO: loadAll()
  REPO->>FS: read()
  FS-->>REPO: books
  SVC->>SVC: mutate status, validate
  SVC->>REPO: saveAll(updatedBooks)
  REPO->>FS: write(updatedBooks) (atomic)
  API-->>UI: 200 updated book
  UI->>UI: update in-memory list
  UI->>UI: recompute counts + filtered list (no reload)
```

### 5.11 UI wireframes and UI states
Dashboard layout:
```text
+--------------------------------------------------------------+
| Personal Reading Shelf                                        |
|--------------------------------------------------------------|
| Add a book                                                    |
|  Title:  [____________________]                              |
|  Author: [____________________]                              |
|  Status: [To Read v]  [Add Book]                              |
|  (inline validation/error area)                               |
|--------------------------------------------------------------|
| Filters:  [All (N)] [To Read (N)] [Reading (N)] [Finished (N)]|
|          (active filter highlighted)                          |
|--------------------------------------------------------------|
| [List / Cards / Table]                                        |
|  - Title — Author   [Status dropdown]                         |
|  - Title — Author   [Status dropdown]                         |
|--------------------------------------------------------------|
| (Global error area)                                           |
+--------------------------------------------------------------+
```

UI states to implement:
- **Loading**: while initial books load.
- **Empty shelf** (All selected, 0 books): “No books yet. Add your first book above.”
- **Filtered empty** (AC4): e.g. when Reading selected and count is 0: “No books in Reading yet.”
- **Validation error** on Add: inline message(s), no change to list/counts.
- **API/persistence error**: show clear message; do not apply optimistic UI updates.

Filtering behavior (core to SCRUM-240):
- Filter control buttons/tabs:
  - All, To Read, Reading, Finished
  - Each shows its count
  - Active filter is visually indicated
- Selecting a filter rerenders the list **client-side** (no full page reload).
- Counts must update immediately after:
  - add succeeds (AC5)
  - status update succeeds (AC6)

Implementation note:
- Maintain a single in-memory array of books in `app.js`.
- Derive:
  - counts by status
  - visible list = filter(books, currentFilter)
- After mutations:
  - either update the in-memory list from API response and recompute, OR re-fetch `GET /api/books` then recompute.
  - Either approach is acceptable as long as there is no full-page reload and UI updates immediately.

## 6) Links for reference only
Confluence design pages:
- Master: https://durgaprasad675106.atlassian.net/wiki/spaces/CAP/pages/68911145/Master+Plan+and+Architecture+-+SCRUM-240
- Architecture: https://durgaprasad675106.atlassian.net/wiki/spaces/CAP/pages/68943876/Architecture+and+System+Design+-+SCRUM-240
- HLD/LLD: https://durgaprasad675106.atlassian.net/wiki/spaces/CAP/pages/68878365/HLD+and+LLD+-+SCRUM-240
- UI Wireframes: https://durgaprasad675106.atlassian.net/wiki/spaces/CAP/pages/68976663/UI+Wireframes+-+SCRUM-240

Plan PR:
- https://github.com/Durgaprasad-Cheerla/github_capstone/pull/14

## 7) Constraints (must follow)
- Use only:
  - Java 17
  - Maven
  - JDK `com.sun.net.httpserver.HttpServer`
  - Jackson (`jackson-databind`)
  - Plain HTML/CSS/JavaScript (no frontend framework)
  - JUnit 5 and Mockito are allowed for tests later
- No new libraries, plugins, frameworks, or external services.
  - Selenium WebDriver and JaCoCo are permitted later for testing only, but are not required now.
- Bind to **127.0.0.1 only**. Never bind to `0.0.0.0`.
- Port and data path must be configurable so tests can inject them.
- Data file must live outside `src/` and `src/main/resources/` and must be gitignored.
- No authentication.
- No hardcoded secrets.
- Ensure safe concurrent access to the data store.
- Add documentation comments on public methods.
- **Do NOT write tests** in this implementation step (tests are created later).
- `pom.xml` exec-maven-plugin (version 3.5.0) must run the entry point class defined above.
- `.github/dependabot.yml` must remain present.
- Never modify files under `.github/workflows`.

## 8) Definition of done
- `mvn clean compile` passes.
- `mvn compile exec:java` starts the app and prints the running URL (loopback).
- App is reachable in browser at: `http://127.0.0.1:8080/` (unless overridden by `-Dapp.port`).
- README.md contains startup instructions and the localhost URL.

## 9) Review gate and commit rules
- Work only on this feature branch: `feature/SCRUM-240-dashboard-status-filters-counts`.
- Do not open a PR.
- Write the code, but **do NOT run `git commit` or `git push` yet**.
- When complete:
  1) run `mvn clean compile` and show the output
  2) show a summary: files created/changed, endpoints, configuration, anything you could not do
  3) stop and wait
- The developer will review using `git status` and `git diff`.
- Commit and push only after the developer replies exactly: **APPROVED**.
- After approval, commit using logical commits with message format:
  - `<type>(SCRUM-240): <description>`
- Then push to the feature branch.
