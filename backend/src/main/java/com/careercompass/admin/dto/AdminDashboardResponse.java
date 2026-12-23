package com.careercompass.admin.dto;

import java.util.List;

public record AdminDashboardResponse(
        long activeStudents,
        long careerTracks,
        int avgReadiness,
        long assessmentsTaken,
        List<RecentActivityItemDto> recentActivity) {}
