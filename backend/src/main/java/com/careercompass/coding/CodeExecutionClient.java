package com.careercompass.coding;

public interface CodeExecutionClient {

    ExecutionOutcome execute(String language, String code, String stdin, int timeLimitMs);

    record ExecutionOutcome(String status, String stdout, String stderr, int exitCode) {}
}
