package com.careercompass.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.career.Career;
import com.careercompass.career.CareerRepository;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CareerRepository careerRepository;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private ReadinessResultRepository readinessResultRepository;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getDashboardSummary_aggregatesCountsAverageAndRecentActivity() {
        UUID assessmentId = UUID.randomUUID();
        User student =
                User.builder().fullName("Aarav Sharma").role(Role.STUDENT).build();
        Career career = Career.builder().careerName("Full-Stack Web Developer").build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(student)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .totalScore(BigDecimal.valueOf(78))
                .completedAt(Instant.parse("2026-12-23T10:00:00Z"))
                .build();
        ReadinessResult readiness = ReadinessResult.builder()
                .assessment(assessment)
                .readinessScore(BigDecimal.valueOf(78.4))
                .readinessStatus(ReadinessStatus.ALMOST_READY)
                .build();

        when(userRepository.countByRole(Role.STUDENT)).thenReturn(12L);
        when(careerRepository.count()).thenReturn(4L);
        when(assessmentRepository.countByStatusIn(anyCollection())).thenReturn(9L);
        when(readinessResultRepository.findAverageReadinessScore()).thenReturn(BigDecimal.valueOf(73.6));
        when(assessmentRepository.findTop10ByStatusInOrderByCompletedAtDesc(anyCollection()))
                .thenReturn(List.of(assessment));
        when(readinessResultRepository.findByAssessment_AssessmentId(assessmentId))
                .thenReturn(Optional.of(readiness));

        AdminDashboardResponse response = adminService.getDashboardSummary();

        assertEquals(12L, response.activeStudents());
        assertEquals(4L, response.careerTracks());
        assertEquals(74, response.avgReadiness());
        assertEquals(9L, response.assessmentsTaken());
        assertEquals(1, response.recentActivity().size());
        assertEquals("Aarav Sharma", response.recentActivity().get(0).studentName());
        assertEquals("On Track", response.recentActivity().get(0).readinessStatus());
    }
}
