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

    @Test
    void mapResponse_stripsSandboxPathFromRuntimeError() {
        PistonExecuteResponse response = new PistonExecuteResponse(
                null,
                new PistonStage(
                        "",
                        "Traceback (most recent call last):\n  File \"/box/submission/main.py\", line 4, in <module>\nNameError: name 'x' is not defined",
                        "",
                        1,
                        null,
                        "RE"));

        CodeExecutionClient.ExecutionOutcome outcome =
                PistonCodeExecutionClient.mapResponse(response, "http://localhost:2000");

        assertEquals("RUNTIME_ERROR", outcome.status());
        assertTrue(outcome.stderr().startsWith("Runtime Error:"));
        assertTrue(outcome.stderr().contains("main.py"));
        assertTrue(!outcome.stderr().contains("/box/submission/"));
    }

    @Test
    void mapResponse_formatsCommonRuntimeMistakesFriendly() {
        PistonExecuteResponse divZero = new PistonExecuteResponse(
                null, new PistonStage("", "ZeroDivisionError: division by zero", "", 1, null, "RE"));
        assertTrue(PistonCodeExecutionClient.mapResponse(divZero, "http://localhost:2000")
                .stderr()
                .startsWith("Division by Zero Error"));

        PistonExecuteResponse indexErr = new PistonExecuteResponse(
                null, new PistonStage("", "java.lang.ArrayIndexOutOfBoundsException: Index 5", "", 1, null, "RE"));
        assertTrue(PistonCodeExecutionClient.mapResponse(indexErr, "http://localhost:2000")
                .stderr()
                .startsWith("Index Out of Bounds Error"));
    }
}
