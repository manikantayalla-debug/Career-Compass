package com.careercompass.admin;

import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.RecentActivityItemDto;
import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.career.CareerRepository;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.user.Role;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<AssessmentStatus> COMPLETED_STATUSES = Set.of(
            AssessmentStatus.SUBMITTED,
            AssessmentStatus.AUTO_SUBMITTED_VIOLATION,
            AssessmentStatus.AUTO_SUBMITTED_TIMEOUT);

    private final UserRepository userRepository;
    private final CareerRepository careerRepository;
    private final AssessmentRepository assessmentRepository;
    private final ReadinessResultRepository readinessResultRepository;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardSummary() {
        long activeStudents = userRepository.countByRole(Role.STUDENT);
        long careerTracks = careerRepository.count();
        long assessmentsTaken = assessmentRepository.countByStatusIn(COMPLETED_STATUSES);

        BigDecimal avgScore = readinessResultRepository.findAverageReadinessScore();
        int avgReadiness = avgScore != null
                ? avgScore.setScale(0, RoundingMode.HALF_UP).intValue()
                : 0;

        List<RecentActivityItemDto> recentActivity = assessmentRepository
                .findTop10ByStatusInOrderByCompletedAtDesc(COMPLETED_STATUSES)
                .stream()
                .map(this::toRecentActivityItem)
                .toList();

        return new AdminDashboardResponse(
                activeStudents, careerTracks, avgReadiness, assessmentsTaken, recentActivity);
    }

    private RecentActivityItemDto toRecentActivityItem(Assessment assessment) {
        ReadinessResult readiness = readinessResultRepository
                .findByAssessment_AssessmentId(assessment.getAssessmentId())
                .orElse(null);

        BigDecimal score = readiness != null
                ? readiness.getReadinessScore()
                : (assessment.getTotalScore() != null ? assessment.getTotalScore() : BigDecimal.ZERO);

        String statusLabel = formatReadinessLabel(readiness != null ? readiness.getReadinessStatus() : null, score);

        return new RecentActivityItemDto(
                assessment.getAssessmentId(),
                assessment.getUser().getFullName(),
                assessment.getCareer().getCareerName(),
                score.setScale(0, RoundingMode.HALF_UP),
                statusLabel,
                assessment.getCompletedAt());
    }

    private String formatReadinessLabel(ReadinessStatus status, BigDecimal score) {
        if (status == ReadinessStatus.READY) {
            return "Job Ready";
        }
        if (status == ReadinessStatus.ALMOST_READY) {
            return "On Track";
        }
        if (status == ReadinessStatus.NOT_READY) {
            return "Needs Practice";
        }
        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) {
            return "Job Ready";
        }
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) {
            return "On Track";
        }
        return "Needs Practice";
    }
}
