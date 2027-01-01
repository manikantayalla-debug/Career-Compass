package com.careercompass.roadmap;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.Difficulty;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqQuestionRepository;
import com.careercompass.assessment.McqResponse;
import com.careercompass.assessment.McqResponseRepository;
import com.careercompass.assessment.dto.McqQuestionDto;
import com.careercompass.career.Topic;
import com.careercompass.career.TopicRepository;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.CodingService;
import com.careercompass.coding.CodingSubmission;
import com.careercompass.coding.CodingSubmissionRepository;
import com.careercompass.coding.TestCase;
import com.careercompass.coding.dto.CodingExecutionResponse;
import com.careercompass.coding.dto.CodingProblemDto;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.CacheConfig;
import com.careercompass.roadmap.RoadmapAiClient.AiGenerationResult;
import com.careercompass.roadmap.RoadmapAiClient.GeneratedPracticeCoding;
import com.careercompass.roadmap.RoadmapAiClient.GeneratedPracticeMcq;
import com.careercompass.roadmap.RoadmapAiClient.GeneratedTestCase;
import com.careercompass.roadmap.dto.PracticeCodeRequest;
import com.careercompass.roadmap.dto.PracticeCodeResponse;
import com.careercompass.roadmap.dto.PracticeMcqResponse;
import com.careercompass.roadmap.dto.PracticeMcqSubmitRequest;
import com.careercompass.roadmap.dto.PracticeMcqSubmitResponse;
import com.careercompass.roadmap.dto.PracticeMcqSubmitResponse.QuestionFeedback;
import com.careercompass.roadmap.dto.RoadmapAiPlan;
import com.careercompass.roadmap.dto.RoadmapAiPlan.TaskPlan;
import com.careercompass.roadmap.dto.RoadmapAiPlan.TopicPlan;
import com.careercompass.roadmap.dto.RoadmapGenerationInput;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.AvailableCodingProblem;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.AvailableResource;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.CodingFailureSignal;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.McqFailureSignal;
import com.careercompass.roadmap.dto.RoadmapGenerationInput.TopicSignal;
import com.careercompass.roadmap.dto.RoadmapResponse;
import com.careercompass.roadmap.dto.RoadmapTaskDto;
import com.careercompass.roadmap.dto.RoadmapTopicDto;
import com.careercompass.skillgap.PerformanceLevel;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.SkillGap;
import com.careercompass.skillgap.SkillGapRepository;
import com.careercompass.skillgap.SkillGapService;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoadmapService {

    static final String FALLBACK_MODEL = "rule-based-fallback";

    private final RoadmapRepository roadmapRepository;
    private final RoadmapTopicRepository roadmapTopicRepository;
    private final RoadmapTaskRepository roadmapTaskRepository;
    private final LearningResourceRepository learningResourceRepository;
    private final PracticeProgressRepository practiceProgressRepository;
    private final SkillGapRepository skillGapRepository;
    private final ReadinessResultRepository readinessResultRepository;
    private final SkillGapService skillGapService;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final McqQuestionRepository mcqQuestionRepository;
    private final McqResponseRepository mcqResponseRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final CodingQuestionRepository codingQuestionRepository;
    private final CodingService codingService;
    private final TopicRepository topicRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final UserRepository userRepository;
    private final RoadmapAiClient roadmapAiClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public RoadmapResponse getActiveRoadmap(UUID userId) {
        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");

        Roadmap existing = roadmapRepository
                .findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE)
                .or(() -> roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(
                        userId, RoadmapStatus.COMPLETED))
                .orElse(null);

        if (existing != null) {
            return buildResponse(existing, careerName);
        }

        Assessment latest = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElse(null);

        if (!isAssessmentFullyCompleted(latest)) {
            return RoadmapResponse.empty(careerName);
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Roadmap created = generateAndPersist(user, latest, careerName);
        return buildResponse(created, careerName);
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public RoadmapResponse regenerateRoadmap(UUID userId) {
        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");

        Assessment latest = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElseThrow(() -> new IllegalArgumentException("Complete your Baseline Assessment first"));

        if (!isAssessmentFullyCompleted(latest)) {
            throw new IllegalArgumentException("Complete both MCQ and Coding assessments before generating a roadmap");
        }

        Roadmap existingForAssessment = roadmapRepository
                .findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE)
                .or(() -> roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(
                        userId, RoadmapStatus.COMPLETED))
                .orElse(null);

        if (existingForAssessment != null
                && existingForAssessment.getAssessment().getAssessmentId().equals(latest.getAssessmentId())
                && !FALLBACK_MODEL.equals(existingForAssessment.getAiModelUsed())) {
            throw new IllegalStateException(
                    "A personalized roadmap has already been generated for your latest assessment. Complete a reassessment to generate a new roadmap.");
        }

        List<Roadmap> activeList = roadmapRepository.findByUser_UserIdAndStatus(userId, RoadmapStatus.ACTIVE);
        for (Roadmap active : activeList) {
            active.setStatus(RoadmapStatus.ARCHIVED);
        }
        roadmapRepository.saveAll(activeList);

        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Roadmap created = generateAndPersist(user, latest, careerName);
        return buildResponse(created, careerName);
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public RoadmapResponse toggleTaskCompletion(UUID userId, Long taskId) {
        RoadmapTask task = roadmapTaskRepository
                .findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap task not found"));

        boolean nextState = !task.isCompleted();
        task.setCompleted(nextState);
        task.setCompletedAt(nextState ? Instant.now() : null);
        roadmapTaskRepository.save(task);

        Roadmap roadmap = rollUpTopicAndRoadmapStatus(userId, task.getRoadmapTopic());
        String careerName = getCareerName(userId);
        return buildResponse(roadmap, careerName);
    }

    @Transactional
    public PracticeMcqResponse getPracticeMcqs(UUID userId, Long taskId) {
        RoadmapTask task = roadmapTaskRepository
                .findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap task not found"));
        Topic topic = task.getRoadmapTopic().getTopic();
        String techName = topic.getSkill().getTechnology().getTechnologyName();
        String skillName = topic.getSkill().getSkillName();
        int limit = task.getMcqQuestionsCount() != null && task.getMcqQuestionsCount() > 0
                ? task.getMcqQuestionsCount()
                : 5;
        int target = task.getTargetScorePercentage() != null ? task.getTargetScorePercentage() : 75;

        Roadmap roadmap = task.getRoadmapTopic().getRoadmap();
        String cacheKey = "practiceMcqs_" + taskId;
        Map<String, Object> rawPayload = roadmap.getRawAiPayload() != null
                ? new LinkedHashMap<>(roadmap.getRawAiPayload())
                : new LinkedHashMap<>();
        Object persistedIdsObj = rawPayload.get(cacheKey);
        if (persistedIdsObj instanceof List<?> rawList && !rawList.isEmpty()) {
            List<Long> ids = rawList.stream()
                    .filter(Number.class::isInstance)
                    .map(n -> ((Number) n).longValue())
                    .toList();
            if (!ids.isEmpty()) {
                List<McqQuestion> persisted = mcqQuestionRepository.findAllById(ids);
                if (!persisted.isEmpty()) {
                    return new PracticeMcqResponse(taskId, topic.getTopicName(), target, toMcqDtos(persisted));
                }
            }
        }

        List<McqQuestion> pooledPractice =
                new ArrayList<>(mcqQuestionRepository.findPracticePoolByTopicId(topic.getTopicId()));
        if (pooledPractice.size() >= limit) {
            Collections.shuffle(pooledPractice);
            List<McqQuestion> reused = pooledPractice.stream().limit(limit).toList();
            rawPayload.put(
                    cacheKey, reused.stream().map(McqQuestion::getQuestionId).toList());
            roadmap.setRawAiPayload(rawPayload);
            roadmapRepository.save(roadmap);
            return new PracticeMcqResponse(taskId, topic.getTopicName(), target, toMcqDtos(reused));
        }

        List<GeneratedPracticeMcq> aiMcqs =
                roadmapAiClient.generatePracticeMcqs(topic.getTopicName(), techName, task.getDescription(), limit);
        if (aiMcqs != null && !aiMcqs.isEmpty()) {
            List<McqQuestion> savedQuestions = new ArrayList<>(aiMcqs.size());
            List<Long> savedIds = new ArrayList<>(aiMcqs.size());
            for (GeneratedPracticeMcq g : aiMcqs) {
                McqQuestion saved = mcqQuestionRepository.save(McqQuestion.builder()
                        .topic(topic)
                        .difficulty(Difficulty.MEDIUM)
                        .questionText(g.questionText())
                        .options(g.options())
                        .correctOptionId(g.correctOptionId())
                        .explanation(g.explanation())
                        .points(1)
                        .active(false)
                        .build());
                savedQuestions.add(saved);
                savedIds.add(saved.getQuestionId());
            }
            rawPayload.put(cacheKey, savedIds);
            roadmap.setRawAiPayload(rawPayload);
            roadmapRepository.save(roadmap);
            return new PracticeMcqResponse(taskId, topic.getTopicName(), target, toMcqDtos(savedQuestions));
        }
        List<McqQuestion> pool = new ArrayList<>(mcqQuestionRepository.findActiveByTopicId(topic.getTopicId()));
        if (pool.size() < limit) {
            Long techId = topic.getSkill().getTechnology().getTechnologyId();
            Set<Long> seenIds = new HashSet<>();
            pool.forEach(q -> seenIds.add(q.getQuestionId()));
            for (McqQuestion q : mcqQuestionRepository.findActiveByTechnologyIds(List.of(techId))) {
                if (seenIds.add(q.getQuestionId())) {
                    pool.add(q);
                }
            }
        }

        UUID assessmentId = task.getRoadmapTopic().getRoadmap().getAssessment().getAssessmentId();
        Set<Long> seenInAssessment = new HashSet<>();
        for (McqResponse resp : mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)) {
            seenInAssessment.add(resp.getQuestion().getQuestionId());
        }

        List<McqQuestion> unseen = new ArrayList<>();
        List<McqQuestion> seen = new ArrayList<>();
        for (McqQuestion q : pool) {
            if (seenInAssessment.contains(q.getQuestionId())) {
                seen.add(q);
            } else {
                unseen.add(q);
            }
        }
        Collections.shuffle(unseen);
        Collections.shuffle(seen);

        List<McqQuestion> ordered = new ArrayList<>(unseen.size() + seen.size());
        ordered.addAll(unseen);
        ordered.addAll(seen);

        List<McqQuestion> selected = ordered.stream().limit(limit).toList();
        return new PracticeMcqResponse(taskId, topic.getTopicName(), target, toMcqDtos(selected));
    }

    private List<McqQuestionDto> toMcqDtos(List<McqQuestion> questions) {
        List<McqQuestionDto> dtos = new ArrayList<>(questions.size());
        for (int i = 0; i < questions.size(); i++) {
            McqQuestion q = questions.get(i);
            dtos.add(new McqQuestionDto(
                    q.getQuestionId(),
                    i + 1,
                    q.getTopic().getSkill().getTechnology().getTechnologyName(),
                    q.getTopic().getSkill().getSkillName(),
                    q.getTopic().getTopicName(),
                    q.getDifficulty(),
                    q.getQuestionText(),
                    q.getOptions(),
                    q.getPoints() != null ? q.getPoints() : 1));
        }
        return dtos;
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public PracticeMcqSubmitResponse submitPracticeMcqs(UUID userId, Long taskId, PracticeMcqSubmitRequest request) {
        RoadmapTask task = roadmapTaskRepository
                .findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap task not found"));

        Map<Long, String> answers = request != null && request.answers() != null ? request.answers() : Map.of();
        if (answers.isEmpty()) {
            throw new IllegalArgumentException("Please answer at least one question before submitting");
        }

        List<McqQuestion> questions = mcqQuestionRepository.findAllById(answers.keySet());
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("No valid questions found for submission");
        }
        int correctCount = 0;
        int totalCount = questions.size();
        List<QuestionFeedback> feedback = new ArrayList<>(questions.size());
        for (McqQuestion q : questions) {
            String selected = answers.get(q.getQuestionId());
            boolean isCorrect = selected != null && selected.equalsIgnoreCase(q.getCorrectOptionId());
            if (isCorrect) {
                correctCount++;
            }
            feedback.add(new QuestionFeedback(
                    q.getQuestionId(),
                    q.getQuestionText(),
                    selected,
                    q.getCorrectOptionId(),
                    isCorrect,
                    q.getExplanation()));
        }

        BigDecimal scorePct = BigDecimal.valueOf(correctCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);
        int target = task.getTargetScorePercentage() != null ? task.getTargetScorePercentage() : 75;
        boolean passed = scorePct.compareTo(BigDecimal.valueOf(target)) >= 0;

        task.setStudentScore(scorePct);
        if (passed) {
            task.setCompleted(true);
            task.setCompletedAt(Instant.now());
        }
        roadmapTaskRepository.save(task);

        Roadmap roadmap = rollUpTopicAndRoadmapStatus(userId, task.getRoadmapTopic());
        return new PracticeMcqSubmitResponse(
                taskId,
                correctCount,
                totalCount,
                scorePct,
                passed,
                feedback,
                buildResponse(roadmap, getCareerName(userId)));
    }

    @Transactional
    public CodingProblemDto getPracticeCodingProblem(UUID userId, Long taskId) {
        RoadmapTask task = roadmapTaskRepository
                .findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap task not found"));

        if (task.getCodingQuestion() != null
                && !task.getCodingQuestion().isActive()
                && hasLeetCodeDriver(task.getCodingQuestion())) {
            return codingService.getPracticeProblem(task.getCodingQuestion().getCodingId());
        }

        Topic topic = task.getRoadmapTopic().getTopic();
        String techName = topic.getSkill().getTechnology().getTechnologyName();

        UUID assessmentId = task.getRoadmapTopic().getRoadmap().getAssessment().getAssessmentId();
        Set<Long> assessmentCodingIds = new HashSet<>();
        List<String> excludedTitles = new ArrayList<>();
        for (AssessmentQuestion aq : assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId)) {
            if (aq.getCodingQuestionId() != null) {
                assessmentCodingIds.add(aq.getCodingQuestionId());
            }
        }
        if (!assessmentCodingIds.isEmpty()) {
            codingQuestionRepository.findAllById(assessmentCodingIds).forEach(cq -> excludedTitles.add(cq.getTitle()));
        }

        Set<Long> usedInRoadmapIds = new HashSet<>();
        UUID roadmapId = task.getRoadmapTopic().getRoadmap().getRoadmapId();
        if (roadmapId != null) {
            List<Long> roadmapTopicIds = roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmapId).stream()
                    .map(RoadmapTopic::getRoadmapTopicId)
                    .toList();
            if (!roadmapTopicIds.isEmpty()) {
                for (RoadmapTask sibling : roadmapTaskRepository.findByRoadmapTopicIds(roadmapTopicIds)) {
                    if (!sibling.getTaskId().equals(task.getTaskId()) && sibling.getCodingQuestion() != null) {
                        usedInRoadmapIds.add(sibling.getCodingQuestion().getCodingId());
                        excludedTitles.add(sibling.getCodingQuestion().getTitle());
                    }
                }
            }
        }

        String focus = task.getTitle() + (task.getDescription() != null ? " — " + task.getDescription() : "");
        GeneratedPracticeCoding aiCoding = roadmapAiClient
                .generatePracticeCoding(topic.getTopicName(), techName, focus, excludedTitles)
                .orElse(null);

        if (aiCoding != null) {
            List<TestCase> candidateCases = new ArrayList<>();
            long seq = 1L;
            for (GeneratedTestCase tc : aiCoding.sampleTestCases()) {
                candidateCases.add(TestCase.builder()
                        .testCaseId(seq++)
                        .inputData(tc.inputData())
                        .expectedOutput(tc.expectedOutput())
                        .hidden(false)
                        .build());
            }
            for (GeneratedTestCase tc : aiCoding.hiddenTestCases()) {
                candidateCases.add(TestCase.builder()
                        .testCaseId(seq++)
                        .inputData(tc.inputData())
                        .expectedOutput(tc.expectedOutput())
                        .hidden(true)
                        .build());
            }

            String pythonDriver =
                    aiCoding.driverCode() != null ? aiCoding.driverCode().get("python") : null;
            List<TestCase> verified = codingService.verifyTestCasesWithPython(
                    aiCoding.referenceSolutionPython(), pythonDriver, candidateCases);
            long verifiedSamples =
                    verified.stream().filter(tc -> !tc.isHidden()).count();
            long verifiedHidden = verified.stream().filter(TestCase::isHidden).count();

            if (verifiedSamples >= 2 && verifiedHidden >= 2) {
                Map<String, String> mergedStarterCode = new java.util.LinkedHashMap<>();
                if (aiCoding.starterCode() != null) {
                    mergedStarterCode.putAll(aiCoding.starterCode());
                }
                if (aiCoding.driverCode() != null) {
                    aiCoding.driverCode().forEach((lang, driver) -> {
                        if (lang != null && driver != null && driver.contains("{{USER_CODE}}")) {
                            mergedStarterCode.put("__driver_" + lang.trim().toLowerCase(java.util.Locale.ROOT), driver);
                        }
                    });
                }
                Difficulty diff =
                        "MEDIUM".equalsIgnoreCase(aiCoding.difficulty()) ? Difficulty.MEDIUM : Difficulty.EASY;
                CodingQuestion saved = codingService.saveVerifiedPracticeProblem(
                        topic,
                        aiCoding.title(),
                        diff,
                        aiCoding.problemStatement(),
                        aiCoding.inputFormat(),
                        aiCoding.outputFormat(),
                        aiCoding.constraints(),
                        mergedStarterCode,
                        verified);
                task.setCodingQuestion(saved);
                task.setTitle(truncate(saved.getTitle(), 255, task.getTitle()));
                roadmapTaskRepository.save(task);
                return codingService.getPracticeProblem(saved.getCodingId());
            }
        }

        List<CodingQuestion> pooledCoding =
                codingQuestionRepository.findPracticePoolByTopicId(topic.getTopicId()).stream()
                        .filter(cq -> !assessmentCodingIds.contains(cq.getCodingId()))
                        .filter(cq -> !usedInRoadmapIds.contains(cq.getCodingId()))
                        .filter(this::hasLeetCodeDriver)
                        .toList();
        if (!pooledCoding.isEmpty()) {
            CodingQuestion reused = pooledCoding.get(0);
            task.setCodingQuestion(reused);
            task.setTitle(truncate(reused.getTitle(), 255, task.getTitle()));
            roadmapTaskRepository.save(task);
            return codingService.getPracticeProblem(reused.getCodingId());
        }

        Long codingId = resolveCodingIdForTask(task);
        if (task.getCodingQuestion() == null) {
            codingQuestionRepository.findById(codingId).ifPresent(cq -> {
                task.setCodingQuestion(cq);
                task.setTitle(truncate(cq.getTitle(), 255, task.getTitle()));
                roadmapTaskRepository.save(task);
            });
        }
        return codingService.getPracticeProblem(codingId);
    }

    private boolean hasLeetCodeDriver(CodingQuestion cq) {
        return cq != null && cq.getStarterCode() != null && cq.getStarterCode().containsKey("__driver_python");
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public PracticeCodeResponse executePracticeCode(
            UUID userId, Long taskId, PracticeCodeRequest request, boolean sampleOnly) {
        RoadmapTask task = roadmapTaskRepository
                .findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadmap task not found"));

        Long codingId = resolveCodingIdForTask(task);
        CodingExecutionResponse exec =
                codingService.executePracticeProblem(codingId, request.language(), request.code(), sampleOnly);

        boolean completedNow = false;
        if (!sampleOnly && exec.totalCount() > 0) {
            task.setStudentScore(exec.scoreAwarded());
            if ("ACCEPTED".equals(exec.executionStatus())) {
                task.setCompleted(true);
                task.setCompletedAt(Instant.now());
                completedNow = true;
            }
            roadmapTaskRepository.save(task);
        }

        Roadmap roadmap = rollUpTopicAndRoadmapStatus(userId, task.getRoadmapTopic());
        return new PracticeCodeResponse(exec, completedNow, buildResponse(roadmap, getCareerName(userId)));
    }

    private Long resolveCodingIdForTask(RoadmapTask task) {
        if (task.getCodingQuestion() != null) {
            return task.getCodingQuestion().getCodingId();
        }
        Long techId =
                task.getRoadmapTopic().getTopic().getSkill().getTechnology().getTechnologyId();
        List<CodingQuestion> pool = codingQuestionRepository.findActiveByTechnologyIds(List.of(techId));
        if (pool.isEmpty()) {
            pool = codingQuestionRepository.findAllActive();
        }
        if (pool.isEmpty()) {
            throw new ResourceNotFoundException("No coding practice problems available yet");
        }
        return pool.get(0).getCodingId();
    }

    private Roadmap rollUpTopicAndRoadmapStatus(UUID userId, RoadmapTopic topic) {
        List<RoadmapTask> topicTasks =
                roadmapTaskRepository.findByRoadmapTopic_RoadmapTopicIdOrderByTaskIdAsc(topic.getRoadmapTopicId());
        long doneCount = topicTasks.stream().filter(RoadmapTask::isCompleted).count();

        RoadmapTopicStatus topicStatus = doneCount == 0
                ? RoadmapTopicStatus.PENDING
                : doneCount == topicTasks.size() ? RoadmapTopicStatus.COMPLETED : RoadmapTopicStatus.IN_PROGRESS;
        topic.setStatus(topicStatus);
        roadmapTopicRepository.save(topic);

        User user = topic.getRoadmap().getUser();
        PracticeProgress progress = practiceProgressRepository
                .findByUser_UserIdAndRoadmapTopic_RoadmapTopicId(userId, topic.getRoadmapTopicId())
                .orElseGet(() -> PracticeProgress.builder()
                        .user(user)
                        .roadmapTopic(topic)
                        .build());
        progress.setQuestionsAttempted(topicTasks.size());
        progress.setQuestionsPassed((int) doneCount);
        progress.setCompletionStatus(
                doneCount == 0
                        ? PracticeCompletionStatus.NOT_STARTED
                        : doneCount == topicTasks.size()
                                ? PracticeCompletionStatus.COMPLETED
                                : PracticeCompletionStatus.IN_PROGRESS);
        practiceProgressRepository.save(progress);

        Roadmap roadmap = topic.getRoadmap();
        List<RoadmapTopic> allTopics = roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmap.getRoadmapId());
        boolean allTopicsDone =
                !allTopics.isEmpty() && allTopics.stream().allMatch(t -> t.getStatus() == RoadmapTopicStatus.COMPLETED);
        roadmap.setStatus(allTopicsDone ? RoadmapStatus.COMPLETED : RoadmapStatus.ACTIVE);
        return roadmapRepository.save(roadmap);
    }

    private boolean isAssessmentFullyCompleted(Assessment assessment) {
        return assessment != null
                && assessment.getStatus() != AssessmentStatus.IN_PROGRESS
                && !assessmentQuestionRepository
                        .findCodingQuestionsByAssessmentId(assessment.getAssessmentId())
                        .isEmpty();
    }

    private String getCareerName(UUID userId) {
        return userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");
    }

    private Roadmap generateAndPersist(User user, Assessment assessment, String careerName) {
        UUID assessmentId = assessment.getAssessmentId();
        List<SkillGap> gaps = skillGapRepository.findByAssessmentIdWithDetails(assessmentId);
        if (gaps.isEmpty()) {
            skillGapService.recomputeForAssessment(assessment);
            gaps = skillGapRepository.findByAssessmentIdWithDetails(assessmentId);
        }

        List<Long> selectedTechIds =
                userTargetTechnologyRepository.findByUserIdWithTechnology(user.getUserId()).stream()
                        .map(ut -> ut.getTechnology().getTechnologyId())
                        .toList();
        List<String> selectedTechNames =
                userTargetTechnologyRepository.findByUserIdWithTechnology(user.getUserId()).stream()
                        .map(ut -> ut.getTechnology().getTechnologyName())
                        .toList();

        Map<Long, Topic> allowedTopics = new LinkedHashMap<>();
        List<TopicSignal> topicSignals = new ArrayList<>();

        for (SkillGap sg : gaps) {
            if (sg.getTopic() == null) continue;
            Topic tp = sg.getTopic();
            allowedTopics.put(tp.getTopicId(), tp);
            topicSignals.add(new TopicSignal(
                    tp.getTopicId(),
                    tp.getTopicName(),
                    tp.getSkill().getSkillName(),
                    tp.getSkill().getTechnology().getTechnologyName(),
                    sg.getPerformancePercentage(),
                    sg.getPerformanceLevel().name()));
        }

        if (!selectedTechIds.isEmpty()) {
            for (Topic tp : topicRepository.findByTechnologyIds(selectedTechIds)) {
                if (!allowedTopics.containsKey(tp.getTopicId()) && topicSignals.size() < 12) {
                    allowedTopics.put(tp.getTopicId(), tp);
                    topicSignals.add(new TopicSignal(
                            tp.getTopicId(),
                            tp.getTopicName(),
                            tp.getSkill().getSkillName(),
                            tp.getSkill().getTechnology().getTechnologyName(),
                            new BigDecimal("50.00"),
                            "UNASSESSED"));
                }
            }
        }

        List<CodingQuestion> codingPool = selectedTechIds.isEmpty()
                ? codingQuestionRepository.findAllActive()
                : codingQuestionRepository.findActiveByTechnologyIds(selectedTechIds);
        if (codingPool.isEmpty()) {
            codingPool = codingQuestionRepository.findAllActive();
        }
        Map<Long, CodingQuestion> codingById = new HashMap<>();
        Map<Long, List<CodingQuestion>> codingByTopicId = new HashMap<>();
        List<AvailableCodingProblem> availableCoding = new ArrayList<>();
        for (CodingQuestion cq : codingPool) {
            codingById.put(cq.getCodingId(), cq);
            codingByTopicId
                    .computeIfAbsent(cq.getTopic().getTopicId(), k -> new ArrayList<>())
                    .add(cq);
            availableCoding.add(new AvailableCodingProblem(
                    cq.getCodingId(),
                    cq.getTopic().getTopicId(),
                    cq.getTitle(),
                    cq.getDifficulty().name()));
        }

        List<Long> topicIds = new ArrayList<>(allowedTopics.keySet());
        Map<Long, List<LearningResource>> resourcesByTopicId = new HashMap<>();
        Map<String, LearningResource> resourceByUrl = new HashMap<>();
        List<AvailableResource> availableResources = new ArrayList<>();
        if (!topicIds.isEmpty()) {
            for (LearningResource lr : learningResourceRepository.findByTopicIdsWithTopics(topicIds)) {
                resourceByUrl.put(lr.getResourceUrl(), lr);
                for (Topic t : lr.getTopics()) {
                    if (allowedTopics.containsKey(t.getTopicId())) {
                        resourcesByTopicId
                                .computeIfAbsent(t.getTopicId(), k -> new ArrayList<>())
                                .add(lr);
                        availableResources.add(new AvailableResource(
                                t.getTopicId(),
                                lr.getResourceTitle(),
                                lr.getResourceUrl(),
                                lr.getResourceType().name()));
                    }
                }
            }
        }

        List<McqFailureSignal> mcqFailures = new ArrayList<>();
        for (McqResponse r : mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)) {
            if (!r.isCorrect() && mcqFailures.size() < 12) {
                Topic tp = r.getQuestion().getTopic();
                String text = r.getQuestion().getQuestionText();
                String snippet = text.length() > 120 ? text.substring(0, 120) + "..." : text;
                mcqFailures.add(new McqFailureSignal(tp.getTopicId(), tp.getTopicName(), snippet));
            }
        }

        List<CodingFailureSignal> codingFailures = new ArrayList<>();
        Set<Long> seenCodingIds = new HashSet<>();
        Set<Long> failedCodingIds = new HashSet<>();
        for (CodingSubmission sub :
                codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId)) {
            Long cId = sub.getCodingQuestion().getCodingId();
            if (seenCodingIds.add(cId) && sub.getTestCasesPassed() < sub.getTotalTestCases()) {
                failedCodingIds.add(cId);
                String stderr = sub.getStderr();
                String stderrSummary =
                        stderr == null ? "" : (stderr.length() > 160 ? stderr.substring(0, 160) + "..." : stderr);
                String code = sub.getSubmittedCode();
                String codeSnippet = code == null ? "" : (code.length() > 350 ? code.substring(0, 350) + "..." : code);
                String category = classifyCodingFailure(
                        sub.getExecutionStatus(), sub.getTestCasesPassed(), sub.getTotalTestCases());
                codingFailures.add(new CodingFailureSignal(
                        cId,
                        sub.getCodingQuestion().getTitle(),
                        sub.getCodingQuestion().getTopic().getTopicId(),
                        sub.getCodingQuestion().getDifficulty().name(),
                        sub.getLanguage(),
                        sub.getExecutionStatus(),
                        category,
                        sub.getTestCasesPassed(),
                        sub.getTotalTestCases(),
                        stderrSummary,
                        codeSnippet));
            }
        }

        for (AssessmentQuestion aq : assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId)) {
            Long cId = aq.getCodingQuestionId();
            if (cId != null && seenCodingIds.add(cId)) {
                failedCodingIds.add(cId);
                CodingQuestion cq = codingById.get(cId);
                if (cq == null) {
                    cq = codingQuestionRepository.findById(cId).orElse(null);
                }
                if (cq != null) {
                    codingFailures.add(new CodingFailureSignal(
                            cId,
                            cq.getTitle(),
                            cq.getTopic().getTopicId(),
                            cq.getDifficulty().name(),
                            "unknown",
                            "UNATTEMPTED",
                            "UNATTEMPTED",
                            0,
                            0,
                            "No submission recorded for this assigned problem.",
                            ""));
                }
            }
        }

        if (!failedCodingIds.isEmpty()) {
            failedCodingIds.forEach(codingById::remove);
            codingByTopicId.values().forEach(list -> list.removeIf(cq -> failedCodingIds.contains(cq.getCodingId())));
            availableCoding.removeIf(ac -> failedCodingIds.contains(ac.codingId()));
        }

        ReadinessResult readiness = readinessResultRepository
                .findByAssessment_AssessmentId(assessmentId)
                .orElse(null);

        RoadmapGenerationInput input = new RoadmapGenerationInput(
                careerName,
                selectedTechNames,
                readiness != null ? readiness.getReadinessScore() : BigDecimal.ZERO,
                readiness != null ? readiness.getReadinessStatus().name() : "NOT_READY",
                topicSignals,
                codingFailures,
                mcqFailures,
                availableCoding,
                availableResources);

        AiGenerationResult aiResult = roadmapAiClient.generateRoadmap(input).orElse(null);
        String modelUsed;
        RoadmapAiPlan plan;
        Map<String, Object> rawPayload;

        if (aiResult != null && hasAnyValidTopic(aiResult.plan(), allowedTopics)) {
            modelUsed = aiResult.modelUsed();
            plan = aiResult.plan();
            rawPayload = aiResult.rawPayload();
        } else {
            modelUsed = FALLBACK_MODEL;
            plan = buildFallbackPlan(careerName, topicSignals, codingFailures, codingByTopicId, resourcesByTopicId);
            rawPayload = objectMapper.convertValue(plan, new TypeReference<>() {});
        }

        Roadmap roadmap = roadmapRepository.save(Roadmap.builder()
                .user(user)
                .assessment(assessment)
                .aiModelUsed(modelUsed)
                .rawAiPayload(rawPayload)
                .summary(plan.summary())
                .status(RoadmapStatus.ACTIVE)
                .build());

        int order = 1;
        Set<Long> topicsWithCodingFailure = new HashSet<>();
        for (CodingFailureSignal cf : codingFailures) {
            if (cf.topicId() != null) {
                topicsWithCodingFailure.add(cf.topicId());
            }
        }
        Set<Long> persistedTopicIds = new HashSet<>();
        for (TopicPlan tpPlan : plan.topics()) {
            if (tpPlan.topicId() == null || !allowedTopics.containsKey(tpPlan.topicId())) {
                continue;
            }
            if (!persistedTopicIds.add(tpPlan.topicId())) {
                continue;
            }
            Topic topic = allowedTopics.get(tpPlan.topicId());
            RoadmapPriority priority = parsePriority(tpPlan.priority());

            RoadmapTopic savedTopic = roadmapTopicRepository.save(RoadmapTopic.builder()
                    .roadmap(roadmap)
                    .topic(topic)
                    .sequenceOrder(order++)
                    .priority(priority)
                    .status(RoadmapTopicStatus.PENDING)
                    .build());

            List<TaskPlan> tasks = tpPlan.tasks() != null ? tpPlan.tasks() : List.of();
            if (tasks.isEmpty()) {
                tasks = defaultTasksForTopic(
                        topic.getTopicName(),
                        codingByTopicId.getOrDefault(topic.getTopicId(), List.of()),
                        resourcesByTopicId.getOrDefault(topic.getTopicId(), List.of()));
            }

            for (TaskPlan tPlan : tasks) {
                RoadmapTaskType taskType = parseTaskType(tPlan.taskType());
                if (taskType == RoadmapTaskType.CODING_CHALLENGE
                        && !isCodingEligibleTopic(
                                topic.getTopicName(),
                                codingByTopicId.getOrDefault(topic.getTopicId(), List.of()),
                                topicsWithCodingFailure.contains(topic.getTopicId()))) {
                    continue;
                }
                CodingQuestion linkedCoding = null;
                if (taskType == RoadmapTaskType.CODING_CHALLENGE && tPlan.codingId() != null) {
                    linkedCoding = codingById.get(tPlan.codingId());
                }
                String safeResourceUrl = null;
                if (taskType == RoadmapTaskType.READING_RESOURCE) {
                    if (tPlan.resourceUrl() != null && resourceByUrl.containsKey(tPlan.resourceUrl())) {
                        safeResourceUrl = tPlan.resourceUrl();
                    } else {
                        List<LearningResource> topicRes =
                                resourcesByTopicId.getOrDefault(topic.getTopicId(), List.of());
                        if (!topicRes.isEmpty()) {
                            safeResourceUrl = topicRes.get(0).getResourceUrl();
                        }
                    }
                }

                roadmapTaskRepository.save(RoadmapTask.builder()
                        .roadmapTopic(savedTopic)
                        .taskType(taskType)
                        .title(truncate(tPlan.title(), 255, "Practice " + topic.getTopicName()))
                        .description(tPlan.description())
                        .targetScorePercentage(
                                tPlan.targetScorePercentage() != null ? tPlan.targetScorePercentage() : 75)
                        .mcqQuestionsCount(tPlan.mcqQuestionsCount() != null ? tPlan.mcqQuestionsCount() : 5)
                        .codingQuestion(linkedCoding)
                        .resourceUrl(safeResourceUrl)
                        .completed(false)
                        .build());
            }
        }

        return roadmap;
    }

    private boolean hasAnyValidTopic(RoadmapAiPlan plan, Map<Long, Topic> allowedTopics) {
        if (plan == null || plan.topics() == null) {
            return false;
        }
        return plan.topics().stream().anyMatch(t -> t.topicId() != null && allowedTopics.containsKey(t.topicId()));
    }

    private RoadmapAiPlan buildFallbackPlan(
            String careerName,
            List<TopicSignal> signals,
            List<CodingFailureSignal> codingFailures,
            Map<Long, List<CodingQuestion>> codingByTopicId,
            Map<Long, List<LearningResource>> resourcesByTopicId) {
        List<TopicSignal> sorted = signals.stream()
                .sorted(Comparator.comparingInt((TopicSignal s) -> priorityRank(s.performanceLevel()))
                        .thenComparing(TopicSignal::performancePercentage))
                .toList();

        Map<Long, CodingFailureSignal> failureByTopic = new HashMap<>();
        for (CodingFailureSignal cf : codingFailures) {
            failureByTopic.putIfAbsent(cf.topicId(), cf);
        }

        List<TopicPlan> topicPlans = new ArrayList<>();
        int seq = 1;
        long weakCount = signals.stream()
                .filter(s -> PerformanceLevel.WEAK.name().equals(s.performanceLevel()))
                .count();

        for (TopicSignal sig : sorted) {
            String priority =
                    switch (sig.performanceLevel()) {
                        case "WEAK" -> "HIGH";
                        case "STRONG" -> "LOW";
                        default -> "MEDIUM";
                    };
            List<TaskPlan> tasks = new ArrayList<>(defaultTasksForTopic(
                    sig.topicName(),
                    codingByTopicId.getOrDefault(sig.topicId(), List.of()),
                    resourcesByTopicId.getOrDefault(sig.topicId(), List.of())));

            CodingFailureSignal cf = failureByTopic.get(sig.topicId());
            if (cf != null) {
                tasks.addAll(buildSteppingStoneTasks(
                        sig.topicName(), cf, codingByTopicId.getOrDefault(sig.topicId(), List.of())));
            }
            topicPlans.add(new TopicPlan(sig.topicId(), seq++, priority, tasks));
        }

        String summary = String.format(
                "Personalized roadmap for %s focusing on %d high-priority gap(s) before moving to intermediate review.",
                careerName, weakCount);
        return new RoadmapAiPlan(summary, topicPlans);
    }

    private List<TaskPlan> defaultTasksForTopic(
            String topicName, List<CodingQuestion> codingList, List<LearningResource> resources) {
        List<TaskPlan> tasks = new ArrayList<>();
        LearningResource res = resources.isEmpty() ? null : resources.get(0);
        tasks.add(new TaskPlan(
                RoadmapTaskType.READING_RESOURCE.name(),
                "Review core concepts: " + topicName,
                res != null
                        ? "Study " + res.getResourceTitle() + " and summarize key rules and pitfalls."
                        : "Review documentation, common patterns, and edge cases for " + topicName + ".",
                75,
                0,
                null,
                res != null ? res.getResourceUrl() : null));

        tasks.add(new TaskPlan(
                RoadmapTaskType.MCQ_PRACTICE.name(),
                "Concept drill: " + topicName + " MCQs",
                "Complete 5 targeted practice questions on " + topicName + " to verify conceptual clarity.",
                75,
                5,
                null,
                null));

        if (!codingList.isEmpty()) {
            CodingQuestion cq = codingList.get(0);
            tasks.add(new TaskPlan(
                    RoadmapTaskType.CODING_CHALLENGE.name(),
                    "Solve: " + cq.getTitle(),
                    "Apply " + topicName + " in code and pass all sample and edge test cases.",
                    80,
                    0,
                    cq.getCodingId(),
                    null));
        }
        return tasks;
    }

    private boolean isCodingEligibleTopic(String topicName, List<CodingQuestion> codingList, boolean hasCodingFailure) {
        if (hasCodingFailure || (codingList != null && !codingList.isEmpty())) {
            return true;
        }
        if (topicName == null || topicName.isBlank()) {
            return false;
        }
        String lower = topicName.toLowerCase(java.util.Locale.ROOT);
        List<String> nonCodingKeywords = List.of(
                "bean",
                "spring",
                "ioc",
                "dependency injection",
                "rest",
                "http",
                "api design",
                "architecture",
                "system design",
                "solid",
                "docker",
                "kubernetes",
                "ci/cd",
                "git",
                "sql",
                "database",
                "normalization",
                "html",
                "css",
                "security",
                "oauth",
                "jwt",
                "testing",
                "junit",
                "mockito",
                "maven",
                "gradle",
                "stream",
                "lambda");
        for (String kw : nonCodingKeywords) {
            if (lower.contains(kw)) {
                return false;
            }
        }
        return true;
    }

    private RoadmapResponse buildResponse(Roadmap roadmap, String careerName) {
        List<RoadmapTopic> topics = roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmap.getRoadmapId());
        List<Long> topicIds =
                topics.stream().map(RoadmapTopic::getRoadmapTopicId).toList();
        Map<Long, List<RoadmapTaskDto>> tasksByTopicId = new HashMap<>();

        int totalTasks = 0;
        int completedTasks = 0;
        if (!topicIds.isEmpty()) {
            for (RoadmapTask t : roadmapTaskRepository.findByRoadmapTopicIds(topicIds)) {
                totalTasks++;
                if (t.isCompleted()) {
                    completedTasks++;
                }
                tasksByTopicId
                        .computeIfAbsent(t.getRoadmapTopic().getRoadmapTopicId(), k -> new ArrayList<>())
                        .add(new RoadmapTaskDto(
                                t.getTaskId(),
                                t.getTaskType(),
                                t.getTitle(),
                                t.getDescription(),
                                t.getTargetScorePercentage(),
                                t.getMcqQuestionsCount(),
                                t.getCodingQuestion() != null
                                        ? t.getCodingQuestion().getCodingId()
                                        : null,
                                t.getCodingQuestion() != null
                                        ? t.getCodingQuestion().getTitle()
                                        : null,
                                t.getResourceUrl(),
                                t.isCompleted(),
                                t.getStudentScore(),
                                t.getCompletedAt()));
            }
        }

        List<RoadmapTopicDto> topicDtos = new ArrayList<>(topics.size());
        for (RoadmapTopic rt : topics) {
            List<RoadmapTaskDto> tDtos = tasksByTopicId.getOrDefault(rt.getRoadmapTopicId(), List.of());
            int done = (int) tDtos.stream().filter(RoadmapTaskDto::completed).count();
            topicDtos.add(new RoadmapTopicDto(
                    rt.getRoadmapTopicId(),
                    rt.getTopic().getTopicId(),
                    rt.getTopic().getTopicName(),
                    rt.getTopic().getSkill().getSkillName(),
                    rt.getTopic().getSkill().getTechnology().getTechnologyName(),
                    rt.getSequenceOrder(),
                    rt.getPriority(),
                    rt.getStatus(),
                    done,
                    tDtos.size(),
                    tDtos));
        }

        int pct = totalTasks > 0 ? Math.round((completedTasks * 100.0f) / totalTasks) : 0;
        return new RoadmapResponse(
                true,
                roadmap.getRoadmapId(),
                roadmap.getAssessment().getAssessmentId(),
                careerName,
                roadmap.getAiModelUsed(),
                roadmap.getSummary(),
                roadmap.getStatus(),
                roadmap.getCreatedAt(),
                totalTasks,
                completedTasks,
                pct,
                topicDtos);
    }

    private List<TaskPlan> buildSteppingStoneTasks(
            String topicName, CodingFailureSignal cf, List<CodingQuestion> unseenTopicProblems) {
        Long altCodingId = unseenTopicProblems.isEmpty()
                ? null
                : unseenTopicProblems.get(0).getCodingId();
        String warmUpTitle;
        String warmUpDesc;
        String transferTitle;
        String transferDesc;

        switch (cf.failureCategory()) {
            case "UNATTEMPTED" -> {
                warmUpTitle = "Warm-up: Core " + topicName + " Input/Output & Logic";
                warmUpDesc = "Build confidence with a simpler " + topicName
                        + " problem: practice reading stdin, breaking the logic into small helper steps, and printing clean output.";
                transferTitle = "Pattern Builder: Guided " + topicName + " Challenge";
                transferDesc = "Apply the " + topicName
                        + " pattern to a fresh problem at a comfortable pace before your next reassessment.";
            }
            case "SYNTAX_OR_COMPILE", "RUNTIME_CRASH" -> {
                warmUpTitle = "Warm-up: " + cf.language() + " Syntax & Bounds Drill (" + topicName + ")";
                warmUpDesc = "Your assessment attempt hit " + cf.executionStatus() + ". Practice clean " + cf.language()
                        + " I/O parsing, return types, and null/index bounds on a short problem.";
                transferTitle = "Pattern Builder: Error-Free " + topicName + " Implementation";
                transferDesc = "Implement a fresh " + topicName + " challenge in " + cf.language()
                        + " and verify edge inputs pass without runtime crashes.";
            }
            case "TIME_COMPLEXITY" -> {
                warmUpTitle = "Warm-up: O(n) Data Structure Lookup (" + topicName + ")";
                warmUpDesc = "Passed " + cf.testCasesPassed() + "/" + cf.totalTestCases()
                        + " cases before Time Limit Exceeded. Practice replacing nested loops with HashMap/Set lookups on a focused warm-up.";
                transferTitle = "Pattern Builder: Optimal Complexity " + topicName + " Problem";
                transferDesc = "Solve a fresh " + topicName
                        + " problem in O(n) or O(n log n) using HashMap, Two Pointers, or Sorting.";
            }
            case "EDGE_CASES_PARTIAL" -> {
                warmUpTitle = "Warm-up: Boundary & Edge-Case Drill (" + topicName + ")";
                warmUpDesc = "Your core logic passed " + cf.testCasesPassed() + "/" + cf.totalTestCases()
                        + " cases. Practice handling empty inputs, duplicates, negative values, and max bounds.";
                transferTitle = "Pattern Builder: Edge-Safe " + topicName + " Challenge";
                transferDesc =
                        "Solve a fresh " + topicName + " problem and test your solution against tricky corner cases.";
            }
            default -> {
                warmUpTitle = "Warm-up: Step-by-Step " + topicName + " Fundamentals";
                warmUpDesc = "Trace small sample inputs by hand and solve an introductory " + topicName
                        + " problem to solidify the core algorithm.";
                transferTitle = "Pattern Builder: Applied " + topicName + " Challenge";
                transferDesc =
                        "Transfer the " + topicName + " technique to a brand-new problem with multiple test cases.";
            }
        }

        return List.of(
                new TaskPlan(RoadmapTaskType.CODING_CHALLENGE.name(), warmUpTitle, warmUpDesc, 75, 0, null, null),
                new TaskPlan(
                        RoadmapTaskType.CODING_CHALLENGE.name(),
                        transferTitle,
                        transferDesc,
                        80,
                        0,
                        altCodingId,
                        null));
    }

    private String classifyCodingFailure(String status, int passed, int total) {
        if ("COMPILE_ERROR".equals(status) || "COMPILATION_ERROR".equals(status)) {
            return "SYNTAX_OR_COMPILE";
        }
        if ("RUNTIME_ERROR".equals(status)) {
            return "RUNTIME_CRASH";
        }
        if ("TIME_LIMIT_EXCEEDED".equals(status)) {
            return "TIME_COMPLEXITY";
        }
        if (passed > 0 && passed < total) {
            return "EDGE_CASES_PARTIAL";
        }
        return "LOGIC_ZERO_PASS";
    }

    private int priorityRank(String level) {
        if ("WEAK".equals(level)) return 0;
        if ("UNASSESSED".equals(level) || "AVERAGE".equals(level)) return 1;
        return 2;
    }

    private RoadmapPriority parsePriority(String raw) {
        if (raw == null) return RoadmapPriority.MEDIUM;
        try {
            return RoadmapPriority.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return RoadmapPriority.MEDIUM;
        }
    }

    private RoadmapTaskType parseTaskType(String raw) {
        if (raw == null) return RoadmapTaskType.READING_RESOURCE;
        try {
            return RoadmapTaskType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return RoadmapTaskType.READING_RESOURCE;
        }
    }

    private String truncate(String val, int maxLen, String fallback) {
        if (val == null || val.isBlank()) return fallback;
        String trimmed = val.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }
}
