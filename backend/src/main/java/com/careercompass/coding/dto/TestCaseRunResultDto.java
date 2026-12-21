package com.careercompass.coding.dto;

public record TestCaseRunResultDto(
        int caseNumber,
        boolean hidden,
        boolean passed,
        String status,
        String inputData,
        String expectedOutput,
        String actualOutput,
        String stderr) {}
