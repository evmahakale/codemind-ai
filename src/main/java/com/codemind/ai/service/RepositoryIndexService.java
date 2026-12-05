package com.codemind.ai.service;

import com.codemind.ai.model.CodeChunk;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

@Service
public class RepositoryIndexService {
    private final List<CodeChunk> chunks = new CopyOnWriteArrayList<>();
    private volatile String repositoryPath;
    private volatile String repositoryName;

    private static final Set<String> EXCLUDED = Set.of(".git", "target", "build", "node_modules", ".idea", ".vscode", "dist", "out");
    private static final Set<String> TEXT_EXTENSIONS = Set.of("java", "xml", "yml", "yaml", "properties", "md", "json", "sql", "js", "ts", "html", "gradle", "txt");

    public synchronized Map<String, Object> index(String pathValue) throws IOException {
        Path root = Paths.get(pathValue).toAbsolutePath().normalize();
        if (!Files.exists(root) || !Files.isDirectory(root)) throw new IllegalArgumentException("Repository path must be an existing directory on the machine running CodeMind AI.");
        chunks.clear();
        int files = 0;
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path file : paths.filter(Files::isRegularFile).filter(p -> !isExcluded(root, p)).toList()) {
                String ext = extension(file);
                if (!TEXT_EXTENSIONS.contains(ext)) continue;
                String content;
                try { content = Files.readString(file, StandardCharsets.UTF_8); } catch (Exception ignored) { continue; }
                if (content.isBlank() || content.length() > 500_000) continue;
                files++;
                String relative = root.relativize(file).toString().replace('\\', '/');
                if (ext.equals("java")) parseJava(relative, content);
                else addTextChunks(relative, content);
            }
        }
        repositoryPath = root.toString();
        repositoryName = root.getFileName() == null ? root.toString() : root.getFileName().toString();
        return Map.of("repositoryName", repositoryName, "repositoryPath", repositoryPath, "filesIndexed", files, "chunksCreated", chunks.size(), "status", "INDEXED");
    }

    private boolean isExcluded(Path root, Path file) {
        Path relative = root.relativize(file);
        for (Path part : relative) if (EXCLUDED.contains(part.toString())) return true;
        return false;
    }

    private String extension(Path file) {
        String name = file.getFileName().toString(); int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private void parseJava(String path, String source) {
        try {
            CompilationUnit cu = StaticJavaParser.parse(source);
            for (TypeDeclaration<?> type : cu.getTypes()) {
                String typeText = type.toString();
                int typeLine = type.getBegin().map(p -> p.line).orElse(1);
                int typeEnd = type.getEnd().map(p -> p.line).orElse(typeLine);
                chunks.add(new CodeChunk(path, type.getNameAsString(), "TYPE", typeLine, typeEnd, trim(typeText, 12_000)));
                for (MethodDeclaration method : type.findAll(MethodDeclaration.class)) {
                    int start = method.getBegin().map(p -> p.line).orElse(typeLine);
                    int end = method.getEnd().map(p -> p.line).orElse(start);
                    chunks.add(new CodeChunk(path, type.getNameAsString() + "." + method.getNameAsString(), "METHOD", start, end, trim(method.toString(), 8_000)));
                }
            }
            if (cu.getTypes().isEmpty()) addTextChunks(path, source);
        } catch (Exception parseError) {
            addTextChunks(path, source);
        }
    }

    private void addTextChunks(String path, String source) {
        String[] lines = source.split("\\R", -1);
        int window = 80;
        for (int i = 0; i < lines.length; i += window) {
            int end = Math.min(lines.length, i + window);
            String content = String.join("\n", Arrays.copyOfRange(lines, i, end));
            if (!content.isBlank()) chunks.add(new CodeChunk(path, path + " [lines " + (i + 1) + "-" + end + "]", "FILE_CHUNK", i + 1, end, trim(content, 8_000)));
        }
    }

    public List<CodeChunk> search(String question, int limit) {
        if (chunks.isEmpty()) return List.of();
        Set<String> terms = tokenize(question);
        return chunks.stream().map(c -> Map.entry(c, score(c, terms)))
                .filter(e -> e.getValue() > 0)
                .sorted((a,b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(limit).map(Map.Entry::getKey).toList();
    }

    private int score(CodeChunk c, Set<String> terms) {
        String haystack = (c.path() + " " + c.symbol() + " " + c.content()).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String term : terms) {
            if (c.symbol().toLowerCase(Locale.ROOT).contains(term)) score += 5;
            if (c.path().toLowerCase(Locale.ROOT).contains(term)) score += 3;
            if (haystack.contains(term)) score++;
        }
        return score;
    }

    private Set<String> tokenize(String text) {
        Set<String> result = new LinkedHashSet<>();
        for (String token : text.toLowerCase(Locale.ROOT).split("[^a-z0-9_]+")) if (token.length() > 2) result.add(token);
        return result;
    }

    private String trim(String text, int max) { return text.length() <= max ? text : text.substring(0, max) + "\n/* truncated for POC context */"; }
    public boolean isIndexed() { return !chunks.isEmpty(); }
    public String repositoryName() { return repositoryName == null ? "No repository indexed" : repositoryName; }
    public String repositoryPath() { return repositoryPath; }
    public int chunkCount() { return chunks.size(); }
}
