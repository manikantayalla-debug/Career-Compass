package com.careercompass.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.careercompass.roadmap.RoadmapAiClient.AiGenerationResult;
import com.careercompass.roadmap.RoadmapAiClient.GeneratedPracticeMcq;
import com.careercompass.roadmap.dto.RoadmapGenerationInput;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.TopicSignal;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GeminiRoadmapAiClientTest {

    @Test
    void returnsEmptyWithoutCallingNetworkWhenApiKeyIsBlank() {
        GeminiRoadmapAiClient client = new GeminiRoadmapAiClient("", "gemini-3.5-flash-lite", "http://127.0.0.1:1");

        RoadmapGenerationInput input = sampleInput();
        assertTrue(client.generateRoadmap(input).isEmpty());
        assertTrue(client.generatePracticeMcqs("REST", "REST APIs", "Idempotency", 5)
                .isEmpty());
        assertTrue(client.generatePracticeCoding("Arrays", "Java", "Two Sum", List.of())
                .isEmpty());
    }

    @Test
    void parsesValidRoadmapJsonFromLocalMockServer() throws Exception {
        String innerJson =
                """
                {"summary":"Focus on REST first.","topics":[{"topicId":10,"sequenceOrder":1,"priority":"HIGH","tasks":[{"taskType":"READING_RESOURCE","title":"Read MDN HTTP","description":"Review PUT vs POST","targetScorePercentage":75}]}]}
                """
                        .replace("\"", "\\\"")
                        .trim();
        String geminiEnvelope =
                String.format("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"%s\"}]}}]}", innerJson);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = geminiEnvelope.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            GeminiRoadmapAiClient client = new GeminiRoadmapAiClient("dummy-key", "gemini-3.5-flash-lite", baseUrl);

            Optional<AiGenerationResult> result = client.generateRoadmap(sampleInput());
            assertTrue(result.isPresent());
            assertEquals("gemini-3.5-flash-lite", result.get().modelUsed());
            assertEquals("Focus on REST first.", result.get().plan().summary());
            assertEquals(1, result.get().plan().topics().size());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallsBackGracefullyWhenMockServerReturns404() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = "{\"error\":{\"code\":404}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            GeminiRoadmapAiClient client = new GeminiRoadmapAiClient("dummy-key", "gemini-3.5-flash-lite", baseUrl);

            assertTrue(client.generateRoadmap(sampleInput()).isEmpty());
            List<GeneratedPracticeMcq> mcqs = client.generatePracticeMcqs("REST", "REST APIs", "Idempotency", 2);
            assertTrue(mcqs.isEmpty());
        } finally {
            server.stop(0);
        }
    }

    private RoadmapGenerationInput sampleInput() {
        return new RoadmapGenerationInput(
                "Java Backend",
                List.of("REST APIs"),
                new BigDecimal("45.00"),
                "NOT_READY",
                List.of(new TopicSignal(10L, "REST Semantics", "HTTP", "REST APIs", new BigDecimal("40.00"), "WEAK")),
                List.of(),
                List.of(),
                List.of(),
                List.of());
    }
}
