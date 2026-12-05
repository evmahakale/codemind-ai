package com.codemind.ai.model;

import jakarta.validation.constraints.NotBlank;

public record IndexRequest(@NotBlank String repositoryPath) {}
