package com.careercompass.admin;

import com.careercompass.admin.dto.AdminCodingItemDto;
import com.careercompass.admin.dto.AdminContentResponse;
import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminMcqItemDto;
import com.careercompass.admin.dto.AdminReportsResponse;
import com.careercompass.admin.dto.AdminStudentReportDto;
import com.careercompass.admin.dto.AdminTopicDto;
import com.careercompass.admin.dto.AdminViolationItemDto;
import com.careercompass.admin.dto.AssessmentTimeLimitsDto;
import com.careercompass.admin.dto.RecentActivityItemDto;
import com.careercompass.admin.dto.SaveMcqQuestionRequest;
import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentSettingsService;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentViolation;
import com.careercompass.assessment.AssessmentViolationRepository;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqQuestionRepository;
import com.careercompass.career.CareerRepository;
import com.careercompass.career.Topic;
import com.careercompass.career.TopicRepository;
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.common.exception.ResourceNotFoundException;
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
    private final McqQuestionRepository mcqQuestionRepository;
    private final CodingQuestionRepository codingQuestionRepository;
    private final AssessmentViolationRepository assessmentViolationRepository;
    private final TopicRepository topicRepository;
    private final AssessmentSettingsService assessmentSettingsService;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardSummary() {
        long activeStudents = userRepository.countByRole(Role.STUDENT);
        long careerTracks = careerRepository.count();
        long assessmentsTaken = assessmentRepository.countByStatusIn(COMPLETED_STATUSES);

        BigDecimal avgScore = readinessResultRepository.findAverageReadinessScore();
        int avgReadiness =
                avgScore != null ? avgScore.setScale(0, RoundingMode.HALF_UP).intValue() : 0;

        List<RecentActivityItemDto> recentActivity =
                assessmentRepository.findTop10ByStatusInOrderByCompletedAtDesc(COMPLETED_STATUSES).stream()
                        .map(this::toRecentActivityItem)
                        .toList();

        return new AdminDashboardResponse(activeStudents, careerTracks, avgReadiness, assessmentsTaken, recentActivity);
    }

    @Transactional(readOnly = true)
    public AdminContentResponse getContentSummary() {
        List<AdminTopicDto> topics = topicRepository.findAllWithHierarchy().stream()
                .map(t -> new AdminTopicDto(
                        t.getTopicId(),
                        t.getSkill().getTechnology().getTechnologyName(),
                        t.getSkill().getSkillName(),
                        t.getTopicName()))
                .toList();
        List<AdminMcqItemDto> mcqs = mcqQuestionRepository.findAllWithHierarchy().stream()
                .map(this::toMcqDto)
                .toList();
        List<AdminCodingItemDto> codings = codingQuestionRepository.findAllWithHierarchy().stream()
                .map(this::toCodingDto)
                .toList();

        long activeMcq = mcqs.stream().filter(AdminMcqItemDto::active).count();
        long activeCoding = codings.stream().filter(AdminCodingItemDto::active).count();

        return new AdminContentResponse(mcqs.size(), activeMcq, codings.size(), activeCoding, topics, mcqs, codings);
    }

    @Transactional
    public AdminMcqItemDto createMcqQuestion(SaveMcqQuestionRequest request) {
        Topic topic = findTopicWithHierarchy(request.topicId());
        validateMcqOptions(request);

        McqQuestion question = McqQuestion.builder()
                .topic(topic)
                .difficulty(request.difficulty())
                .questionText(request.questionText().trim())
                .options(request.options())
                .correctOptionId(request.correctOptionId().trim())
                .explanation(
                        request.explanation() != null ? request.explanation().trim() : null)
                .points(request.points() != null ? request.points() : 1)
                .active(true)
                .build();

        return toMcqDto(mcqQuestionRepository.save(question));
    }

    @Transactional
    public AdminMcqItemDto updateMcqQuestion(Long questionId, SaveMcqQuestionRequest request) {
        McqQuestion question = mcqQuestionRepository
                .findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("MCQ question not found"));
        Topic topic = findTopicWithHierarchy(request.topicId());
        validateMcqOptions(request);

        question.setTopic(topic);
        question.setDifficulty(request.difficulty());
        question.setQuestionText(request.questionText().trim());
        question.setOptions(request.options());
        question.setCorrectOptionId(request.correctOptionId().trim());
        question.setExplanation(
                request.explanation() != null ? request.explanation().trim() : null);
        question.setPoints(request.points() != null ? request.points() : 1);

        return toMcqDto(mcqQuestionRepository.save(question));
    }

    private Topic findTopicWithHierarchy(Long topicId) {
        return topicRepository.findById(topicId).orElseThrow(() -> new ResourceNotFoundException("Topic not found"));
    }

    private void validateMcqOptions(SaveMcqQuestionRequest request) {
        boolean matchesOption = request.options().stream()
                .anyMatch(opt -> opt.id() != null
                        && opt.id().equals(request.correctOptionId().trim()));
        if (!matchesOption) {
            throw new IllegalArgumentException("Correct option ID must match one of the provided options");
        }
    }

    @Transactional(readOnly = true)
    public AdminReportsResponse getReports() {
        List<AdminStudentReportDto> studentReports =
                assessmentRepository.findAllByStatusInOrderByCompletedAtDesc(COMPLETED_STATUSES).stream()
                        .map(this::toStudentReportDto)
                        .toList();

        List<AdminViolationItemDto> violations = assessmentViolationRepository.findTop25ByOrderByLoggedAtDesc().stream()
                .map(this::toViolationDto)
                .toList();

        return new AdminReportsResponse(studentReports, violations);
    }

    public AssessmentTimeLimitsDto getTimeLimits() {
        return new AssessmentTimeLimitsDto(
                assessmentSettingsService.getMcqDurationMinutes(),
                assessmentSettingsService.getCodingDurationMinutes());
    }

    public AssessmentTimeLimitsDto updateTimeLimits(AssessmentTimeLimitsDto request) {
        assessmentSettingsService.updateTimeLimits(request.mcqDurationMinutes(), request.codingDurationMinutes());
        return getTimeLimits();
    }

    @Transactional
    public AdminMcqItemDto toggleMcqQuestion(Long questionId) {
        McqQuestion question = mcqQuestionRepository
                .findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("MCQ question not found"));
        question.setActive(!question.isActive());
        McqQuestion saved = mcqQuestionRepository.save(question);
        return toMcqDto(saved);
    }

    @Transactional
    public AdminCodingItemDto toggleCodingQuestion(Long codingId) {
        CodingQuestion question = codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding question not found"));
        question.setActive(!question.isActive());
        CodingQuestion saved = codingQuestionRepository.save(question);
        return toCodingDto(saved);
    }

    private AdminMcqItemDto toMcqDto(McqQuestion q) {
        return new AdminMcqItemDto(
                q.getQuestionId(),
                q.getTopic().getTopicId(),
                q.getTopic().getSkill().getTechnology().getTechnologyName(),
                q.getTopic().getTopicName(),
                q.getDifficulty().name(),
                q.getQuestionText(),
                q.getOptions(),
                q.getCorrectOptionId(),
                q.getExplanation(),
                q.getPoints(),
                q.isActive());
    }

    private AdminCodingItemDto toCodingDto(CodingQuestion q) {
        return new AdminCodingItemDto(
                q.getCodingId(),
                q.getTopic().getSkill().getTechnology().getTechnologyName(),
                q.getTopic().getTopicName(),
                q.getTitle(),
                q.getDifficulty().name(),
                q.getPoints(),
                q.isActive());
    }

    private AdminStudentReportDto toStudentReportDto(Assessment assessment) {
        ReadinessResult readiness = readinessResultRepository
                .findByAssessment_AssessmentId(assessment.getAssessmentId())
                .orElse(null);

        BigDecimal rawScore = readiness != null
                ? readiness.getReadinessScore()
                : (assessment.getTotalScore() != null ? assessment.getTotalScore() : BigDecimal.ZERO);

        int readinessPct = rawScore.setScale(0, RoundingMode.HALF_UP).intValue();
        String statusLabel = formatReadinessLabel(readiness != null ? readiness.getReadinessStatus() : null, rawScore);

        return new AdminStudentReportDto(
                assessment.getAssessmentId(),
                assessment.getUser().getFullName(),
                assessment.getUser().getEmail(),
                assessment.getCareer().getCareerName(),
                assessment.getMcqScore() != null ? assessment.getMcqScore() : BigDecimal.ZERO,
                assessment.getCodingScore() != null ? assessment.getCodingScore() : BigDecimal.ZERO,
                readinessPct,
                statusLabel,
                assessment.getStrikeCount(),
                assessment.getCompletedAt());
    }

    private AdminViolationItemDto toViolationDto(AssessmentViolation v) {
        return new AdminViolationItemDto(
                v.getViolationId(),
                v.getAssessment().getAssessmentId(),
                v.getAssessment().getUser().getFullName(),
                v.getAssessment().getUser().getEmail(),
                v.getViolationType().name(),
                v.getStrikeNumber(),
                v.getLoggedAt(),
                v.getSnapshotData());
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
