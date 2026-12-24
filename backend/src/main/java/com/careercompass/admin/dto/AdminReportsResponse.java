package com.careercompass.admin.dto;

import java.util.List;

public record AdminReportsResponse(
        List<AdminStudentReportDto> studentReports, List<AdminViolationItemDto> violations) {}
