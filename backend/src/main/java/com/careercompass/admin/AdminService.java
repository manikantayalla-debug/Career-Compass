package com.careercompass.admin;

import com.careercompass.admin.dto.AddTechnologyRequest;
import com.careercompass.admin.dto.AdminCodingItemDto;
import com.careercompass.admin.dto.AdminContentResponse;
import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminMcqItemDto;
import com.careercompass.admin.dto.AdminReportsResponse;
import com.careercompass.admin.dto.AdminStudentDetailResponse;
import com.careercompass.admin.dto.AdminStudentItemDto;
import com.careercompass.admin.dto.AdminStudentReportDto;
import com.careercompass.admin.dto.AdminTestCaseDto;
import com.careercompass.admin.dto.AdminTopicDto;
import com.careercompass.admin.dto.AdminViolationItemDto;
import com.careercompass.admin.dto.AssessmentTimeLimitsDto;
import com.careercompass.admin.dto.CreateCareerRequest;
import com.careercompass.admin.dto.RecentActivityItemDto;
import com.careercompass.admin.dto.SaveCodingQuestionRequest;
import com.careercompass.admin.dto.SaveMcqQuestionRequest;
import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentSettingsService;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentViolation;
import com.careercompass.assessment.AssessmentViolationRepository;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqQuestionRepository;
import com.careercompass.career.Career;
import com.careercompass.career.CareerRepository;
import com.careercompass.career.CareerType;
import com.careercompass.career.Skill;
import com.careercompass.career.SkillRepository;
import com.careercompass.career.Technology;
import com.careercompass.career.TechnologyRepository;
import com.careercompass.career.Topic;
import com.careercompass.career.TopicRepository;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.career.dto.CareerOptionDto;
import com.careercompass.career.dto.TechnologyDto;
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.TestCase;
import com.careercompass.coding.TestCaseRepository;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.CacheConfig;
import com.careercompass.progress.ProgressService;
import com.careercompass.progress.dto.ResultsProgressResponse;
import com.careercompass.roadmap.PracticeProgressRepository;
import com.careercompass.roadmap.RoadmapRepository;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DataIntegrityViolationException;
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
    private final TechnologyRepository technologyRepository;
    private final SkillRepository skillRepository;
    private final AssessmentRepository assessmentRepository;
    private final ReadinessResultRepository readinessResultRepository;
    private final McqQuestionRepository mcqQuestionRepository;
    private final CodingQuestionRepository codingQuestionRepository;
    private final TestCaseRepository testCaseRepository;
    private final AssessmentViolationRepository assessmentViolationRepository;
    private final TopicRepository topicRepository;
    private final AssessmentSettingsService assessmentSettingsService;
    private final RoadmapRepository roadmapRepository;
    private final PracticeProgressRepository practiceProgressRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final ProgressService progressService;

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

    @CacheEvict(cacheNames = CacheConfig.CAREERS_CACHE, allEntries = true)
    @Transactional
    public CareerOptionDto createCareerTrack(CreateCareerRequest request) {
        String name = request.name().trim();
        boolean duplicate = careerRepository.findAllByOrderByCareerIdAsc().stream()
                .anyMatch(c -> c.getCareerName().equalsIgnoreCase(name));
        if (duplicate) {
            throw new IllegalArgumentException("A career track named '" + name + "' already exists");
        }
        Career savedCareer = careerRepository.save(Career.builder()
                .careerName(name)
                .description(
                        request.description() != null ? request.description().trim() : null)
                .careerType(request.careerType() != null ? request.careerType() : CareerType.TECH)
                .build());
        Technology tech = createTechnologyWithDefaultTopic(
                savedCareer, request.initialTechnologyName(), request.initialTechnologyDescription(), null);
        return CareerOptionDto.from(savedCareer, List.of(TechnologyDto.from(tech)));
    }

    @CacheEvict(cacheNames = CacheConfig.CAREERS_CACHE, allEntries = true)
    @Transactional
    public TechnologyDto addTechnologyToCareer(Long careerId, AddTechnologyRequest request) {
        Career career = careerRepository
                .findById(careerId)
                .orElseThrow(() -> new ResourceNotFoundException("Career track not found"));
        String techName = request.name().trim();
        boolean duplicate = technologyRepository.findByCareer_CareerIdOrderByTechnologyIdAsc(careerId).stream()
                .anyMatch(t -> t.getTechnologyName().equalsIgnoreCase(techName));
        if (duplicate) {
            throw new IllegalArgumentException(
                    "Technology '" + techName + "' already exists in " + career.getCareerName());
        }
        Technology savedTech =
                createTechnologyWithDefaultTopic(career, techName, request.description(), request.defaultTopicName());
        return TechnologyDto.from(savedTech);
    }

    private Technology createTechnologyWithDefaultTopic(
            Career career, String techName, String techDescription, String defaultTopicName) {
        String cleanTechName = techName.trim();
        Technology savedTech = technologyRepository.save(Technology.builder()
                .career(career)
                .technologyName(cleanTechName)
                .description(techDescription != null ? techDescription.trim() : null)
                .build());
        Skill savedSkill = skillRepository.save(Skill.builder()
                .technology(savedTech)
                .skillName(cleanTechName + " Fundamentals")
                .weightage(1)
                .build());
        String topicName = (defaultTopicName != null && !defaultTopicName.isBlank())
                ? defaultTopicName.trim()
                : cleanTechName + " Core Concepts";
        topicRepository.save(Topic.builder()
                .skill(savedSkill)
                .topicName(topicName)
                .description("Core concepts and practice for " + cleanTechName)
                .build());
        return savedTech;
    }

    @Transactional
    public void deleteMcqQuestion(Long questionId) {
        McqQuestion question = mcqQuestionRepository
                .findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("MCQ question not found"));
        try {
            mcqQuestionRepository.delete(question);
            mcqQuestionRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "Cannot delete MCQ question because it is referenced by existing student assessments. Disable it instead.");
        }
    }

    @Transactional
    public void deleteCodingQuestion(Long codingId) {
        CodingQuestion question = codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding question not found"));
        try {
            testCaseRepository.deleteByCodingQuestion_CodingId(codingId);
            codingQuestionRepository.delete(question);
            codingQuestionRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "Cannot delete coding problem because it is referenced by existing student assessments or roadmaps. Disable it instead.");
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

    @Transactional
    public AdminCodingItemDto createCodingQuestion(SaveCodingQuestionRequest request) {
        Topic topic = findTopicWithHierarchy(request.topicId());

        CodingQuestion question = CodingQuestion.builder()
                .topic(topic)
                .title(request.title().trim())
                .difficulty(request.difficulty())
                .problemStatement(request.problemStatement().trim())
                .inputFormat(request.inputFormat().trim())
                .outputFormat(request.outputFormat().trim())
                .constraints(
                        request.constraints() != null ? request.constraints().trim() : null)
                .starterCode(mergeStarterCode(null, request.starterCode()))
                .points(request.points())
                .active(true)
                .build();

        CodingQuestion saved = codingQuestionRepository.save(question);
        List<TestCase> savedCases = replaceTestCases(saved, request.testCases());
        return toCodingDto(saved, savedCases);
    }

    @Transactional
    public AdminCodingItemDto updateCodingQuestion(Long codingId, SaveCodingQuestionRequest request) {
        CodingQuestion question = codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding question not found"));
        Topic topic = findTopicWithHierarchy(request.topicId());

        question.setTopic(topic);
        question.setTitle(request.title().trim());
        question.setDifficulty(request.difficulty());
        question.setProblemStatement(request.problemStatement().trim());
        question.setInputFormat(request.inputFormat().trim());
        question.setOutputFormat(request.outputFormat().trim());
        question.setConstraints(
                request.constraints() != null ? request.constraints().trim() : null);
        question.setStarterCode(mergeStarterCode(question.getStarterCode(), request.starterCode()));
        question.setPoints(request.points());

        CodingQuestion saved = codingQuestionRepository.save(question);
        List<TestCase> savedCases = replaceTestCases(saved, request.testCases());
        return toCodingDto(saved, savedCases);
    }

    private Map<String, String> mergeStarterCode(Map<String, String> existing, Map<String, String> incoming) {
        Map<String, String> merged = new LinkedHashMap<>();
        if (existing != null) {
            existing.forEach((k, v) -> {
                if (k.startsWith("__driver_")) {
                    merged.put(k, v);
                }
            });
        }
        if (incoming != null) {
            incoming.forEach((k, v) -> {
                if (k != null && !k.startsWith("__driver_") && v != null && !v.isBlank()) {
                    merged.put(k, v);
                }
            });
        }
        return merged;
    }

    private List<TestCase> replaceTestCases(CodingQuestion question, List<AdminTestCaseDto> cases) {
        List<TestCase> existing =
                testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(question.getCodingId());
        if (!existing.isEmpty()) {
            testCaseRepository.deleteAll(existing);
        }
        List<TestCase> toSave = cases.stream()
                .map(tc -> TestCase.builder()
                        .codingQuestion(question)
                        .inputData(tc.inputData().trim())
                        .expectedOutput(tc.expectedOutput().trim())
                        .hidden(tc.hidden())
                        .build())
                .toList();
        return testCaseRepository.saveAll(toSave);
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
        List<TestCase> cases = testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(q.getCodingId());
        return toCodingDto(q, cases);
    }

    private AdminCodingItemDto toCodingDto(CodingQuestion q, List<TestCase> cases) {
        Map<String, String> visibleStarterCode = new LinkedHashMap<>();
        if (q.getStarterCode() != null) {
            q.getStarterCode().forEach((k, v) -> {
                if (!k.startsWith("__driver_")) {
                    visibleStarterCode.put(k, v);
                }
            });
        }
        List<AdminTestCaseDto> tcDtos = cases.stream()
                .map(tc -> new AdminTestCaseDto(
                        tc.getTestCaseId(), tc.getInputData(), tc.getExpectedOutput(), tc.isHidden()))
                .toList();
        return new AdminCodingItemDto(
                q.getCodingId(),
                q.getTopic().getTopicId(),
                q.getTopic().getSkill().getTechnology().getTechnologyName(),
                q.getTopic().getTopicName(),
                q.getTitle(),
                q.getDifficulty().name(),
                q.getProblemStatement(),
                q.getInputFormat(),
                q.getOutputFormat(),
                q.getConstraints(),
                visibleStarterCode,
                q.getPoints(),
                q.isActive(),
                tcDtos);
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
                assessment.getUser().getUserId(),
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

    @Transactional(readOnly = true)
    public List<AdminStudentItemDto> getStudents() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.STUDENT).stream()
                .map(user -> {
                    String careerName = userCareerProfileRepository
                            .findByUser_UserIdAndPrimaryTrue(user.getUserId())
                            .map(p -> p.getCareer().getCareerName())
                            .orElse("Not onboarded");
                    int assessmentCount = assessmentRepository
                            .findByUser_UserIdOrderByStartedAtAsc(user.getUserId())
                            .size();
                    return new AdminStudentItemDto(
                            user.getUserId(),
                            user.getFullName(),
                            user.getEmail(),
                            user.getPrnRollNo(),
                            careerName,
                            assessmentCount,
                            user.getCreatedAt());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminStudentDetailResponse getStudentDetail(UUID userId) {
        User user = findStudentOrThrow(userId);
        ResultsProgressResponse progress = progressService.getResultsProgress(user.getUserId());
        List<AdminViolationItemDto> violations =
                assessmentViolationRepository.findByAssessment_User_UserIdOrderByLoggedAtDesc(user.getUserId()).stream()
                        .map(this::toViolationDto)
                        .toList();

        return new AdminStudentDetailResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getPrnRollNo(),
                progress.careerName(),
                user.getCreatedAt(),
                progress.baselineScore(),
                progress.latestScore(),
                progress.scoreDelta(),
                progress.overallReadiness(),
                progress.readinessStatus(),
                progress.roadmapCompletedTasks(),
                progress.roadmapTotalTasks(),
                progress.roadmapCompletionPercentage(),
                progress.attempts(),
                progress.topicProgress(),
                violations);
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public void resetStudentProgress(UUID userId) {
        User user = findStudentOrThrow(userId);
        practiceProgressRepository.deleteByUserId(user.getUserId());
        roadmapRepository.deleteByUserId(user.getUserId());
        assessmentRepository.deleteByUserId(user.getUserId());
        userTargetTechnologyRepository.deleteByUser_UserId(user.getUserId());
        userCareerProfileRepository.deleteByUser_UserId(user.getUserId());
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public void deleteStudent(UUID userId) {
        User user = findStudentOrThrow(userId);
        userRepository.delete(user);
    }

    private User findStudentOrThrow(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != Role.STUDENT) {
            throw new IllegalArgumentException("Only student accounts can be reset or deleted");
        }
        return user;
    }
}
