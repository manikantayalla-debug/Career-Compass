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

            if (response == null || response.run() == null) {
                throw new SandboxUnavailableException("Empty response from Piston sandbox at " + pistonUrl, null);
            }

            if (response.compile() != null && response.compile().code() != 0) {
                String compileErr = response.compile().stderr() != null
                                && !response.compile().stderr().isBlank()
                        ? response.compile().stderr()
                        : response.compile().output();
                return new ExecutionOutcome(
                        "COMPILE_ERROR",
                        "",
                        safeString(compileErr),
                        response.compile().code());
            }

            PistonStage run = response.run();
            String status = run.code() == 0 ? "ACCEPTED" : "RUNTIME_ERROR";
            return new ExecutionOutcome(status, safeString(run.stdout()), safeString(run.stderr()), run.code());
        } catch (RestClientResponseException ex) {
            throw new IllegalArgumentException(
                    "Piston rejected execution (" + ex.getStatusCode() + "): " + ex.getResponseBodyAsString());
        } catch (RestClientException ex) {
            throw new SandboxUnavailableException(
                    "Code execution sandbox (Piston) is unavailable at " + pistonUrl + " (" + ex.getMessage() + ")",
                    ex);
        }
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

    record PistonStage(String stdout, String stderr, String output, int code) {}

    record PistonExecuteResponse(PistonStage compile, PistonStage run) {}
}
