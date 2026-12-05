# GitHub Capstone Project

This repository provides a reusable Agentic SDLC workflow intended to adapt to the user-provided story and approved requirements, rather than assume a particular product. Each project should derive its requirements, design, plan, implementation, review, and verification from that project's scope.

The current repository's implementation scaffold is a Java 17 Maven starter: `org.example.App` prints `Hello World!`. The workflow is product-agnostic, but its current technology standards in `.github/standards/TechStack.md` are Java/Maven-specific; supporting other technology stacks requires updating those standards and the specialist agents that enforce them.

No project-specific `requirements.md`, architecture, implementation plan, review, or verification artifacts are currently approved in this checkout. A project's completeness cannot be assessed until its story is supplied and the workflow produces and approves those artifacts.

## Approved Technology Profile

The workflow is product-agnostic. This capstone's implementation standards currently approve:
- Java 17
- Maven 3.9.9 (via Maven Wrapper)
- JUnit 5
- Mockito
- Jackson
- Java built-in `HttpServer`
- Plain HTML, CSS, and JavaScript

These are approved technologies, not all features of the current starter application. The implementation is currently a Java entry point and test scaffold; use the technology profile in `.github/standards/TechStack.md` when planning this capstone.

## Project Structure

```text
.github/
  agents/
  standards/
  dependabot.yml
src/
  main/java/
  test/java/
.mvn/
  wrapper/
README.md
pom.xml
mvnw
mvnw.cmd
```

## Prerequisites

- Java 17 JDK
- Internet access to download Maven Wrapper dependencies on first use

## Build and test

From PowerShell at the repository root, use the Maven Wrapper:

```powershell
.\mvnw.cmd clean verify
```

The current test suite checks that the application entry point runs. Run the application with:

```powershell
.\mvnw.cmd exec:java
```

## Running the Personal Reading Shelf (SCRUM-240)

Start the app (binds to loopback only):

```powershell
.\mvnw.cmd compile exec:java
```

Then open: **http://127.0.0.1:8080/**

Configuration (system properties):
- `-Dapp.port=8080` — HTTP port (default `8080`)
- `-Dapp.dataDir=data` — data directory (default `data`, file `data/books.json`, gitignored)

Example: `.\mvnw.cmd compile exec:java "-Dapp.port=9090"`

API: `GET /api/books`, `POST /api/books`, `PUT /api/books/{id}/status`.
