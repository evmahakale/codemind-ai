package com.codemind.ai.model;

public record CodeChunk(String path, String symbol, String kind, int startLine, int endLine, String content) {}
