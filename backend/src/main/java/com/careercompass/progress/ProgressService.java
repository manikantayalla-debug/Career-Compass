package com.careercompass.progress;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.progress.dto.ReassessmentEligibilityResponse;
import com.careercompass.progress.dto.ResultsProgressResponse;
import com.careercompass.progress.dto.ResultsProgressResponse.AssessmentAttemptDto;
import com.careercompass.progress.dto.ResultsProgressResponse.TopicProgressDto;
import com.careercompass.roadmap.Roadmap;
import com.careercompass.roadmap.RoadmapRepository;
import com.careercompass.roadmap.RoadmapStatus;
import com.careercompass.roadmap.RoadmapTask;
import com.careercompass.roadmap.RoadmapTaskRepository;
import com.careercompass.roadmap.RoadmapTopic;
import com.careercompass.roadmap.RoadmapTopicRepository;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.skillgap.SkillGap;
import com.careercompass.skillgap.SkillGapRepository;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProgressService {

    private static final BigDecimal TARGET_READINESS = new BigDecimal("85.00");

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final ReadinessResultRepository readinessResultRepository;
    private final SkillGapRepository skillGapRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapTopicRepository roadmapTopicRepository;
    private final RoadmapTaskRepository roadmapTaskRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ReassessmentEligibilityResponse getReassessmentEligibility(UUID userId) {
        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");

        List<Assessment> allAssessments = assessmentRepository.findByUser_UserIdOrderByStartedAtAsc(userId);
        Assessment baseline = allAssessments.stream()
                .filter(a -> a.getAssessmentType() == AssessmentType.BASELINE && isAssessmentFullyCompleted(a))
                .findFirst()
                .orElse(null);

        boolean hasBaseline = baseline != null;
        BigDecimal baselineScore =
                baseline != null && baseline.getTotalScore() != null ? baseline.getTotalScore() : BigDecimal.ZERO;

        List<Assessment> completedReassessments = allAssessments.stream()
                .filter(a -> a.getAssessmentType() == AssessmentType.REASSESSMENT && isAssessmentFullyCompleted(a))
                .toList();
        BigDecimal latestReassessmentScore = completedReassessments.isEmpty()
                ? null
                : completedReassessments.get(completedReassessments.size() - 1).getTotalScore();

        boolean hasInProgressReassessment = allAssessments.stream()
                .anyMatch(a -> a.getAssessmentType() == AssessmentType.REASSESSMENT
                        && a.getStatus() == AssessmentStatus.IN_PROGRESS);

        RoadmapStats roadmapStats = computeRoadmapStats(userId);
        boolean eligible;
        String reason;

        if (!hasBaseline) {
            eligible = false;
            reason = "Complete your Baseline Assessment first to unlock Reassessment.";
        } else if (hasInProgressReassessment) {
            eligible = true;
            reason = "Resume your in-progress Reassessment.";
        } else if (roadmapStats.hasRoadmap() && !roadmapStats.completed()) {
            eligible = false;
            reason = String.format(
                    "Complete your personalized roadmap tasks (%d/%d done) before taking a Reassessment.",
                    roadmapStats.completedTasks(), roadmapStats.totalTasks());
        } else {
            eligible = true;
            reason = "You have completed your practice roadmap and are eligible for Reassessment.";
        }

        return new ReassessmentEligibilityResponse(
                eligible,
                reason,
                careerName,
                hasBaseline,
                baselineScore,
                TARGET_READINESS,
                roadmapStats.hasRoadmap(),
                roadmapStats.completed(),
                roadmapStats.completedTasks(),
                roadmapStats.totalTasks(),
                roadmapStats.completionPercentage(),
                completedReassessments.size(),
                latestReassessmentScore,
                hasInProgressReassessment);
    }

    @Transactional(readOnly = true)
    public void assertReassessmentEligible(UUID userId) {
        ReassessmentEligibilityResponse eligibility = getReassessmentEligibility(userId);
        if (!eligibility.eligible()) {
            throw new IllegalArgumentException(eligibility.reason());
        }
    }

    @Transactional(readOnly = true)
    public ResultsProgressResponse getResultsProgress(UUID userId) {
        User user = userRepository.findById(userId).orElse(null);
        String studentName = user != null ? user.getFullName() : "Student";
        String email = user != null ? user.getEmail() : "";

        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");

        List<Assessment> all = assessmentRepository.findByUser_UserIdOrderByStartedAtAsc(userId);
        List<Assessment> completed =
                all.stream().filter(this::isAssessmentFullyCompleted).toList();

        List<AssessmentAttemptDto> attempts = new ArrayList<>(completed.size());
        for (Assessment a : completed) {
            ReadinessResult rr = readinessResultRepository
                    .findByAssessment_AssessmentId(a.getAssessmentId())
                    .orElse(null);
            attempts.add(new AssessmentAttemptDto(
                    a.getAssessmentId(),
                    a.getAssessmentType(),
                    a.getStatus(),
                    a.getMcqScore(),
                    a.getCodingScore(),
                    a.getTotalScore(),
                    rr != null ? rr.getReadinessScore() : BigDecimal.ZERO,
                    a.getStartedAt(),
                    a.getCompletedAt()));
        }

        RoadmapStats roadmapStats = computeRoadmapStats(userId);

        if (completed.isEmpty()) {
            return new ResultsProgressResponse(
                    studentName,
                    email,
                    careerName,
                    false,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    ReadinessStatus.NOT_READY,
                    roadmapStats.completedTasks(),
                    roadmapStats.totalTasks(),
                    roadmapStats.completionPercentage(),
                    attempts,
                    List.of());
        }

        Assessment first = completed.get(0);
        Assessment latest = completed.get(completed.size() - 1);

        BigDecimal baselineScore = first.getTotalScore() != null ? first.getTotalScore() : BigDecimal.ZERO;
        BigDecimal latestScore = latest.getTotalScore() != null ? latest.getTotalScore() : BigDecimal.ZERO;
        BigDecimal scoreDelta = latestScore.subtract(baselineScore);

        ReadinessResult latestReadiness = readinessResultRepository
                .findByAssessment_AssessmentId(latest.getAssessmentId())
                .orElse(null);
        BigDecimal overallReadiness = latestReadiness != null ? latestReadiness.getReadinessScore() : BigDecimal.ZERO;
        ReadinessStatus readinessStatus =
                latestReadiness != null ? latestReadiness.getReadinessStatus() : ReadinessStatus.NOT_READY;

        List<SkillGap> baselineGaps = skillGapRepository.findByAssessmentIdWithDetails(first.getAssessmentId());
        List<SkillGap> latestGaps = first.getAssessmentId().equals(latest.getAssessmentId())
                ? baselineGaps
                : skillGapRepository.findByAssessmentIdWithDetails(latest.getAssessmentId());

        Map<Long, BigDecimal> baselineByTopic = new LinkedHashMap<>();
        for (SkillGap bg : baselineGaps) {
            Long key = bg.getTopic() != null
                    ? bg.getTopic().getTopicId()
                    : bg.getSkill().getSkillId();
            baselineByTopic.put(key, bg.getPerformancePercentage());
        }

        List<TopicProgressDto> topicProgress = new ArrayList<>(latestGaps.size());
        for (SkillGap lg : latestGaps) {
            Long key = lg.getTopic() != null
                    ? lg.getTopic().getTopicId()
                    : lg.getSkill().getSkillId();
            String topicName = lg.getTopic() != null
                    ? lg.getTopic().getTopicName()
                    : lg.getSkill().getSkillName();
            String techName = lg.getSkill().getTechnology().getTechnologyName();
            BigDecimal latestPct = lg.getPerformancePercentage();
            BigDecimal basePct = baselineByTopic.getOrDefault(key, latestPct);
            topicProgress.add(new TopicProgressDto(
                    key,
                    topicName,
                    techName,
                    basePct,
                    latestPct,
                    latestPct.subtract(basePct),
                    lg.getPerformanceLevel()));
        }

        return new ResultsProgressResponse(
                studentName,
                email,
                careerName,
                true,
                baselineScore,
                latestScore,
                scoreDelta,
                overallReadiness,
                readinessStatus,
                roadmapStats.completedTasks(),
                roadmapStats.totalTasks(),
                roadmapStats.completionPercentage(),
                attempts,
                topicProgress);
    }

    private boolean isAssessmentFullyCompleted(Assessment assessment) {
        return assessment != null
                && assessment.getStatus() != AssessmentStatus.IN_PROGRESS
                && !assessmentQuestionRepository
                        .findCodingQuestionsByAssessmentId(assessment.getAssessmentId())
                        .isEmpty();
    }

    private RoadmapStats computeRoadmapStats(UUID userId) {
        Roadmap roadmap = roadmapRepository
                .findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE)
                .or(() -> roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(
                        userId, RoadmapStatus.COMPLETED))
                .orElse(null);
        if (roadmap == null) {
            return new RoadmapStats(false, false, 0, 0, 0);
        }
        List<RoadmapTopic> topics = roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmap.getRoadmapId());
        List<Long> topicIds =
                topics.stream().map(RoadmapTopic::getRoadmapTopicId).toList();
        if (topicIds.isEmpty()) {
            return new RoadmapStats(true, roadmap.getStatus() == RoadmapStatus.COMPLETED, 0, 0, 100);
        }
        List<RoadmapTask> tasks = roadmapTaskRepository.findByRoadmapTopicIds(topicIds);
        int total = tasks.size();
        int done = (int) tasks.stream().filter(RoadmapTask::isCompleted).count();
        int pct = total > 0 ? Math.round((done * 100.0f) / total) : 100;
        boolean completed = roadmap.getStatus() == RoadmapStatus.COMPLETED || (total > 0 && done == total);
        return new RoadmapStats(true, completed, done, total, pct);
    }

    private record RoadmapStats(
            boolean hasRoadmap, boolean completed, int completedTasks, int totalTasks, int completionPercentage) {}
}
