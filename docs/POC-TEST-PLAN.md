# CodeMind AI POC – Demonstration Test Plan

## Demo setup

1. Start Ollama and pull `qwen2.5-coder:7b`.
2. Start the Spring Boot application.
3. Open `http://localhost:8080`.
4. Index a local Java Spring Boot repository.

## Demo scenarios

| Scenario | Prompt / action | Expected outcome |
|---|---|---|
| Repository ingestion | Index a local project | File count and searchable chunk count appear |
| Class discovery | Ask “Explain CustomerService” | Answer references matching class/method evidence |
| API discovery | Ask “Where are REST endpoints defined?” | Relevant controller files are retrieved |
| Business flow | Ask “Explain customer onboarding” | Evidence-grounded explanation, with uncertainty where code evidence is incomplete |
| No index | Ask before indexing | Assistant requests repository indexing |
| Model offline | Stop Ollama and ask a question | Retrieved symbols shown with MODEL_UNAVAILABLE status |

## Acceptance criteria

- Application starts on port 8080.
- Health endpoint returns `UP`.
- A valid repository path is indexed without modifying source files.
- Java class and method symbols are extracted.
- Chat response includes evidence file paths and line ranges.
- Model failures do not crash the application.

## Known limitations

- Index exists only in application memory and is lost on restart.
- Retrieval uses lexical matching, not semantic embeddings.
- Java parsing currently extracts top-level types and their methods; it is not a complete call graph.
- No GitHub authentication, multi-user authorization or repository history support.
- No code execution, test execution or automatic source modification.
