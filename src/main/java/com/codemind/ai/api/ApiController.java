package com.codemind.ai.api;

import com.codemind.ai.model.ChatRequest;
import com.codemind.ai.model.IndexRequest;
import com.codemind.ai.service.DeveloperAssistantService;
import com.codemind.ai.service.RepositoryIndexService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final RepositoryIndexService index;
    private final DeveloperAssistantService assistant;
    public ApiController(RepositoryIndexService index, DeveloperAssistantService assistant) { this.index = index; this.assistant = assistant; }

    @GetMapping("/health") public Map<String, Object> health() { return Map.of("status", "UP", "product", "CodeMind AI", "indexed", index.isIndexed(), "chunks", index.chunkCount()); }
    @PostMapping("/projects/index") public Map<String, Object> index(@Valid @RequestBody IndexRequest request) {
        try { return index.index(request.repositoryPath()); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Repository indexing failed: " + e.getMessage()); }
    }
    @GetMapping("/projects/current") public Map<String, Object> current() { return Map.of("repositoryName", index.repositoryName(), "repositoryPath", index.repositoryPath() == null ? "" : index.repositoryPath(), "indexed", index.isIndexed(), "chunks", index.chunkCount()); }
    @PostMapping("/assistant/chat") public DeveloperAssistantService.Answer chat(@Valid @RequestBody ChatRequest request) { return assistant.ask(request.question()); }
}
