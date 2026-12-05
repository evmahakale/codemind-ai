package com.codemind.ai.service;

import com.codemind.ai.model.CodeChunk;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeveloperAssistantService {
    private final RepositoryIndexService index;
    private final OllamaService ollama;
    public DeveloperAssistantService(RepositoryIndexService index, OllamaService ollama) { this.index = index; this.ollama = ollama; }

    public Answer ask(String question) {
        if (!index.isIndexed()) return new Answer("INDEX_REQUIRED", "Please index a repository before asking codebase questions.", List.of(), "NONE");
        List<CodeChunk> matches = index.search(question, 8);
        if (matches.isEmpty()) return new Answer("NO_MATCHES", "I could not find relevant indexed code. Try using a class, method, API or domain term from the repository.", List.of(), "LOCAL_SEARCH");
        String context = matches.stream().map(c -> "FILE: " + c.path() + " | SYMBOL: " + c.symbol() + " | LINES: " + c.startLine() + "-" + c.endLine() + "\n" + c.content()).collect(Collectors.joining("\n\n---\n\n"));
        String prompt = "Developer question:\n" + question + "\n\nRepository evidence:\n" + context + "\n\nAnswer with a concise explanation. Cite evidence using file paths and line ranges. Separate facts from assumptions. If evidence is insufficient, say so. Do not invent classes, methods or dependencies.";
        try {
            String response = ollama.chat("You are CodeMind AI, a careful senior software engineer. Use only supplied repository evidence for claims about this codebase. Never claim to have executed code.", prompt);
            return new Answer("SUCCESS", response, matches.stream().map(c -> new Evidence(c.path(), c.symbol(), c.startLine(), c.endLine())).toList(), "OLLAMA:" + ollama.model());
        } catch (Exception e) {
            String fallback = "Ollama is not reachable. Relevant repository evidence was retrieved, but no LLM explanation was generated. Start Ollama and pull the configured model.\n\nRetrieved symbols:\n" + matches.stream().map(c -> "- " + c.symbol() + " (" + c.path() + ", lines " + c.startLine() + "-" + c.endLine() + ")").collect(Collectors.joining("\n"));
            return new Answer("MODEL_UNAVAILABLE", fallback, matches.stream().map(c -> new Evidence(c.path(), c.symbol(), c.startLine(), c.endLine())).toList(), "LOCAL_SEARCH");
        }
    }

    public record Evidence(String file, String symbol, int startLine, int endLine) {}
    public record Answer(String status, String answer, List<Evidence> evidence, String engine) {}
}
