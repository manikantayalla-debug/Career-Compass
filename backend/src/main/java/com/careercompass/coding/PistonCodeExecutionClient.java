package com.careercompass.coding;

import com.careercompass.common.exception.SandboxUnavailableException;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PistonCodeExecutionClient implements CodeExecutionClient {

    private final RestClient restClient;
    private final String pistonUrl;

    public PistonCodeExecutionClient(@Value("${app.piston.url:http://localhost:2000}") String pistonUrl) {
        this.pistonUrl = pistonUrl;
        this.restClient = RestClient.builder()
                .requestFactory(new SimpleClientHttpRequestFactory())
                .baseUrl(pistonUrl)
                .build();
    }

    @Override
    public ExecutionOutcome execute(String language, String code, String stdin, int timeLimitMs) {
        LanguageSpec spec = resolveLanguage(language);
        PistonExecuteRequest payload = new PistonExecuteRequest(
                spec.pistonLanguage(), "*", List.of(new PistonFile(spec.fileName(), code)), stdin != null ? stdin : "");

        try {
            PistonExecuteResponse response = restClient
                    .post()
                    .uri("/api/v2/execute")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(PistonExecuteResponse.class);

            return mapResponse(response, pistonUrl);
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException(
                    "Code execution failed (" + ex.getStatusCode() + "): " + ex.getResponseBodyAsString());
        } catch (RestClientException ex) {
            throw new SandboxUnavailableException(
                    "Code execution sandbox (Piston) is unavailable at " + pistonUrl + " (" + ex.getMessage() + ")",
                    ex);
        }
    }

    static ExecutionOutcome mapResponse(PistonExecuteResponse response, String pistonUrl) {
        if (response == null || response.run() == null) {
            throw new SandboxUnavailableException("Empty response from Piston sandbox at " + pistonUrl, null);
        }

        if (response.compile() != null
                && (response.compile().code() == null || response.compile().code() != 0)) {
            String rawCompile = safeString(response.compile().stderr()).isEmpty()
                    ? safeString(response.compile().output())
                    : safeString(response.compile().stderr());
            String cleanedCompile = rawCompile.replace("/box/submission/", "").trim();
            String friendlyCompile = cleanedCompile.isEmpty()
                    ? "Compilation failed. Please check your syntax and types."
                    : "Compilation Error:\n" + cleanedCompile;
            int compileCode =
                    response.compile().code() != null ? response.compile().code() : -1;
            return new ExecutionOutcome("COMPILE_ERROR", "", friendlyCompile, compileCode);
        }

        PistonStage run = response.run();
        String rawStdout = safeString(run.stdout());
        String rawStderr = safeString(run.stderr());
        String lowerStderr = rawStderr.toLowerCase(Locale.ROOT);

        if ("TO".equalsIgnoreCase(run.status())
                || "SIGKILL".equalsIgnoreCase(run.signal())
                || "SIGXCPU".equalsIgnoreCase(run.signal())
                || rawStderr.contains("Sandbox keeper received fatal signal")) {
            return new ExecutionOutcome(
                    "TIME_LIMIT_EXCEEDED",
                    rawStdout,
                    "Time Limit Exceeded: your code took too long to finish (check for infinite loops).",
                    -1);
        }

        if ("SIGSEGV".equalsIgnoreCase(run.signal())
                || lowerStderr.contains("memoryerror")
                || lowerStderr.contains("outofmemoryerror")
                || lowerStderr.contains("heap out of memory")) {
            return new ExecutionOutcome(
                    "MEMORY_LIMIT_EXCEEDED",
                    rawStdout,
                    "Memory Limit Exceeded: your code used more memory than allowed.",
                    -1);
        }

        if (run.code() == null) {
            return new ExecutionOutcome(
                    "TIME_LIMIT_EXCEEDED",
                    rawStdout,
                    "Time Limit Exceeded: your code was stopped before finishing.",
                    -1);
        }

        if (run.code() == 0) {
            return new ExecutionOutcome("ACCEPTED", rawStdout, rawStderr, 0);
        }

        String friendlyRuntime = formatRuntimeError(rawStderr, run.code());
        return new ExecutionOutcome("RUNTIME_ERROR", rawStdout, friendlyRuntime, run.code());
    }

    private static String formatRuntimeError(String rawStderr, int exitCode) {
        if (rawStderr.isEmpty()) {
            return "Runtime Error (exit code " + exitCode + "): your program crashed before finishing.";
        }
        String cleaned = rawStderr.replace("/box/submission/", "").trim();
        String lower = cleaned.toLowerCase(Locale.ROOT);

        if (lower.contains("recursionerror")
                || lower.contains("stackoverflowerror")
                || lower.contains("maximum call stack")) {
            return "Stack Overflow / Recursion Limit Exceeded (check your base case).\n" + cleaned;
        }
        if (lower.contains("zerodivisionerror") || lower.contains("/ by zero")) {
            return "Division by Zero Error (check your divisor before dividing).\n" + cleaned;
        }
        if (lower.contains("indexerror") || lower.contains("indexoutofboundsexception")) {
            return "Index Out of Bounds Error (check your array or string indices).\n" + cleaned;
        }
        if (lower.contains("nullpointerexception")
                || lower.contains("cannot read properties of null")
                || lower.contains("cannot read properties of undefined")) {
            return "Null / Undefined Reference Error (check for null or missing values).\n" + cleaned;
        }
        if (lower.contains("syntaxerror") || lower.contains("indentationerror")) {
            return "Syntax Error (check your indentation, brackets, or quotes):\n" + cleaned;
        }
        return "Runtime Error:\n" + cleaned;
    }

    private static LanguageSpec resolveLanguage(String language) {
        String normalized = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "python", "py" -> new LanguageSpec("python", "main.py");
            case "javascript", "js", "node" -> new LanguageSpec("javascript", "main.js");
            case "java" -> new LanguageSpec("java", "Main.java");
            case "c++", "cpp" -> new LanguageSpec("c++", "main.cpp");
            default -> throw new IllegalArgumentException("Unsupported language: " + language);
        };
    }

    private static String safeString(String value) {
        return value == null ? "" : value.trim();
    }

    private record LanguageSpec(String pistonLanguage, String fileName) {}

    record PistonFile(String name, String content) {}

    record PistonExecuteRequest(String language, String version, List<PistonFile> files, String stdin) {}

    record PistonStage(String stdout, String stderr, String output, Integer code, String signal, String status) {}

    record PistonExecuteResponse(PistonStage compile, PistonStage run) {}
}
