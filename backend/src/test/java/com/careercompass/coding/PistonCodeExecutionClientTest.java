package com.careercompass.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.careercompass.coding.PistonCodeExecutionClient.PistonExecuteResponse;
import com.careercompass.coding.PistonCodeExecutionClient.PistonStage;
import org.junit.jupiter.api.Test;

class PistonCodeExecutionClientTest {

    @Test
    void mapResponse_handlesInfiniteLoopTimeout() {
        PistonExecuteResponse response = new PistonExecuteResponse(
                null, new PistonStage("", "Sandbox keeper received fatal signal 6", "", null, "SIGKILL", "TO"));

        CodeExecutionClient.ExecutionOutcome outcome =
                PistonCodeExecutionClient.mapResponse(response, "http://localhost:2000");

        assertEquals("TIME_LIMIT_EXCEEDED", outcome.status());
        assertTrue(outcome.stderr().contains("infinite loops"));
    }

    @Test
    void mapResponse_handlesMemoryLimitExceeded() {
        PistonExecuteResponse response = new PistonExecuteResponse(
                null, new PistonStage("", "java.lang.OutOfMemoryError: Java heap space", "", 1, null, "RE"));

        CodeExecutionClient.ExecutionOutcome outcome =
                PistonCodeExecutionClient.mapResponse(response, "http://localhost:2000");

        assertEquals("MEMORY_LIMIT_EXCEEDED", outcome.status());
        assertTrue(outcome.stderr().contains("more memory than allowed"));
    }

    @Test
    void mapResponse_handlesCompileError() {
        PistonExecuteResponse response = new PistonExecuteResponse(
                new PistonStage("", "Main.java:3: error: ';' expected", "", 1, null, "RE"),
                new PistonStage("", "", "", 0, null, null));

        CodeExecutionClient.ExecutionOutcome outcome =
                PistonCodeExecutionClient.mapResponse(response, "http://localhost:2000");

        assertEquals("COMPILE_ERROR", outcome.status());
        assertTrue(outcome.stderr().startsWith("Compilation Error:"));
    }

    @Test
    void mapResponse_handlesRuntimeErrorWithEmptyStderr() {
        PistonExecuteResponse response = new PistonExecuteResponse(null, new PistonStage("", "", "", 1, null, "RE"));

        CodeExecutionClient.ExecutionOutcome outcome =
                PistonCodeExecutionClient.mapResponse(response, "http://localhost:2000");

        assertEquals("RUNTIME_ERROR", outcome.status());
        assertTrue(outcome.stderr().contains("exit code 1"));
    }
}
