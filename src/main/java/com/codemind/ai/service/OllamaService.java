package com.codemind.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Service
public class OllamaService {
    @Value("${codemind.ollama.url:http://localhost:11434}") private String ollamaUrl;
    @Value("${codemind.ollama.model:qwen2.5-coder:7b}") private String model;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public String chat(String system, String prompt) throws Exception {
        String body = mapper.writeValueAsString(Map.of("model", model, "stream", false, "messages", new Object[]{Map.of("role", "system", "content", system), Map.of("role", "user", "content", prompt)}));
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(ollamaUrl + "/api/chat"))
                .timeout(Duration.ofSeconds(120)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 300) throw new IllegalStateException("Ollama returned HTTP " + response.statusCode() + ": " + response.body());
        JsonNode json = mapper.readTree(response.body());
        return json.path("message").path("content").asText("No response content returned by Ollama.");
    }

    public String model() { return model; }
}
