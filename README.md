# CodeMind AI – POC 1.0

**Tagline:** Intelligence for every line of code.

A local-first developer intelligence proof of concept. The **React + Vite frontend** connects to a **Java 17 / Spring Boot backend**. It indexes a Java repository, extracts Java types and methods with JavaParser, retrieves relevant code chunks using lightweight lexical search, and asks a local Ollama model to explain retrieved evidence.

## What works in this POC

- React developer workspace built with Vite.
- Local repository indexing using an absolute folder path.
- Java AST extraction for top-level types and methods.
- Text chunking for XML, YAML, properties, Markdown, JSON, SQL, JavaScript and TypeScript.
- Keyword-based retrieval of relevant code chunks.
- Ollama chat integration with source-file and line-range evidence.
- Graceful fallback when Ollama is unavailable.
- Spring Boot serves the production-built React application and REST APIs.

## Technology stack

| Layer | Technology |
|---|---|
| Frontend | React 18, Vite |
| Backend | Java 17, Spring Boot 3 |
| Code parsing | JavaParser |
| Local LLM | Ollama |
| Retrieval | In-memory lexical search (POC) |
| Packaging | Docker multi-stage build |

## Prerequisites

- Java 17 or later
- Maven 3.8+
- Node.js 20+ and npm (for frontend development/build)
- Ollama installed locally (optional for indexing; required for LLM-generated answers)
- A local Git checkout of a Java project to analyze

## 1. Start Ollama

```bash
ollama pull qwen2.5-coder:7b
ollama serve
```

If your machine has limited memory, choose a smaller model and set `OLLAMA_MODEL` accordingly.

## 2. Run in local development mode

Open terminal 1, from the project root:

```bash
mvn spring-boot:run
```

Open terminal 2:

```bash
cd frontend
npm install
npm run dev
```

Open the Vite development URL: http://localhost:5173

Vite proxies `/api` requests to Spring Boot at `http://localhost:8080`.

## 3. Build React and run the integrated Spring Boot application

From the project root:

```bash
cd frontend
npm install
npm run build
cd ..
mvn spring-boot:run
```

Open http://localhost:8080. The React production bundle is generated into `src/main/resources/static` and served by Spring Boot.

## 4. Index a repository

Enter the absolute path to a local repository folder in the UI, for example:

```text
/Users/your-user/workspace/customer-service
```

Click **Analyze repository**. The backend process must be able to read that path. This POC indexes the current working tree, not Git history.

## 5. Ask questions

Try:

- Explain the customer onboarding flow.
- Where are the REST controllers defined?
- Explain what `CustomerService` does.
- Find code related to payment processing.
- Which repository classes access customer data?

Answers include retrieved source files, symbols and line ranges. Always verify generated explanations against the source.

## API quick reference

Health:

```bash
curl http://localhost:8080/api/health
```

Index a local repository:

```bash
curl -X POST http://localhost:8080/api/projects/index \
  -H 'Content-Type: application/json' \
  -d '{"repositoryPath":"/absolute/path/to/your/repository"}'
```

Ask a question:

```bash
curl -X POST http://localhost:8080/api/assistant/chat \
  -H 'Content-Type: application/json' \
  -d '{"question":"Explain the customer onboarding flow"}'
```

## Configuration

Defaults are in `src/main/resources/application.yml`.

```bash
OLLAMA_URL=http://localhost:11434
OLLAMA_MODEL=qwen2.5-coder:7b
```

## Docker

Build and run:

```bash
docker compose up --build
```

The container exposes the app on `http://localhost:8080`. For repository indexing, remember that a host directory must be mounted into the container and the mounted path supplied to the UI. Ollama is expected on the host at port 11434 by the provided compose configuration.

## Security warning

Run this POC only on a trusted local machine. The repository-index endpoint accepts a filesystem path and reads files accessible to the backend process. Do not expose the service to a public network. Do not index secrets, private keys, `.env` files or sensitive production data. Before enterprise use, add authentication, authorization, path allow-listing, secret scanning, audit logs, tenant isolation and secure credential handling.

## Current architecture

```text
React + Vite UI
      |
      v
Spring Boot REST API
      |
      +--> Repository Index Service
      |       +--> File filtering
      |       +--> JavaParser AST extraction
      |       +--> Text chunking
      |       +--> In-memory code index
      |
      +--> Developer Assistant Service
              +--> Lexical retrieval
              +--> Context assembly
              +--> Ollama /api/chat
              +--> Answer + evidence
```

## POC limitations and next milestones

This is a demonstrable POC, not a production-ready enterprise product. Retrieval is currently in-memory and lexical. PostgreSQL/pgvector, Neo4j, GitHub OAuth, multi-user access, robust call-graph analysis, automated test execution and enterprise security are future milestones.

1. Replace lexical retrieval with embeddings and PostgreSQL + pgvector.
2. Add a GitHub App integration and branch/commit-aware indexing.
3. Add dependency graph extraction using imports, annotations, injected beans and method calls.
4. Add a dedicated debugging workflow for stack traces and logs.
5. Add impact analysis using the dependency graph and Git diffs.
6. Add authentication, RBAC, project isolation and audit logs.
