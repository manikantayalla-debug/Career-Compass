package com.careercompass.coding;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentSettingsService;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.QuestionStatus;
import com.careercompass.assessment.QuestionType;
import com.careercompass.career.Technology;
import com.careercompass.career.TechnologyRepository;
import com.careercompass.career.Topic;
import com.careercompass.career.UserTargetTechnology;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.dto.CodingExecutionResponse;
import com.careercompass.coding.dto.CodingProblemDto;
import com.careercompass.coding.dto.CodingSessionResponse;
import com.careercompass.coding.dto.CodingStatusResponse;
import com.careercompass.coding.dto.RunCodeRequest;
import com.careercompass.coding.dto.SampleTestCaseDto;
import com.careercompass.coding.dto.TestCaseRunResultDto;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.CacheConfig;
import com.careercompass.skillgap.SkillGapService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CodingService {

    static final int MAX_CODING_PROBLEMS = 2;
    static final int MAX_STRIKES = 3;
    private static final ExecutorService PISTON_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "piston-exec");
        t.setDaemon(true);
        return t;
    });

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final CodingQuestionRepository codingQuestionRepository;
    private final TestCaseRepository testCaseRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final TechnologyRepository technologyRepository;
    private final CodeExecutionClient codeExecutionClient;
    private final AssessmentSettingsService assessmentSettingsService;
    private final SkillGapService skillGapService;

    @Transactional(readOnly = true)
    public CodingStatusResponse getCodingStatus(UUID userId) {
        Assessment latest = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElse(null);
        if (latest == null) {
            return new CodingStatusResponse(false, false, false, BigDecimal.ZERO);
        }
        List<AssessmentQuestion> assignedCoding =
                assessmentQuestionRepository.findCodingQuestionsByAssessmentId(latest.getAssessmentId());
        boolean hasAssigned = !assignedCoding.isEmpty();
        boolean inProgress = latest.getStatus() == AssessmentStatus.IN_PROGRESS;
        boolean mcqCompleted = hasAssigned || !inProgress;
        boolean codingCompleted = hasAssigned && !inProgress;
        boolean codingInProgress = hasAssigned && inProgress;
        return new CodingStatusResponse(
                mcqCompleted,
                codingCompleted,
                codingInProgress,
                latest.getCodingScore() != null ? latest.getCodingScore() : BigDecimal.ZERO);
    }

    @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public CodingSessionResponse startOrResumeCoding(UUID userId) {
        Assessment assessment = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElseThrow(() -> new IllegalArgumentException("Please complete the Baseline MCQ Assessment first"));

        List<AssessmentQuestion> existingAssigned =
                assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessment.getAssessmentId());

        if (existingAssigned.isEmpty() && assessment.getStatus() == AssessmentStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Please complete the MCQ section before starting the Coding section.");
        }
        if (!existingAssigned.isEmpty() && assessment.getStatus() != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("You have already completed the coding assessment for this attempt.");
        }

        if (assessment.getStatus() == AssessmentStatus.SUBMITTED) {
            assessment.setStatus(AssessmentStatus.IN_PROGRESS);
            assessmentRepository.save(assessment);
        }

        List<CodingQuestion> problems;
        if (!existingAssigned.isEmpty()) {
            List<Long> ids = existingAssigned.stream()
                    .map(AssessmentQuestion::getCodingQuestionId)
                    .toList();
            Map<Long, CodingQuestion> byId = new LinkedHashMap<>();
            codingQuestionRepository.findAllById(ids).forEach(q -> byId.put(q.getCodingId(), q));
            problems = ids.stream().map(byId::get).filter(q -> q != null).toList();
        } else {
            problems = assignCodingProblems(userId, assessment);
        }

        List<CodingProblemDto> dtos = new ArrayList<>(problems.size());
        for (int i = 0; i < problems.size(); i++) {
            dtos.add(toProblemDto(problems.get(i), i + 1));
        }

        int durationMinutes =
                assessmentSettingsService != null && assessmentSettingsService.getCodingDurationMinutes() > 0
                        ? assessmentSettingsService.getCodingDurationMinutes()
                        : AssessmentSettingsService.DEFAULT_CODING_DURATION_MINUTES;

        return new CodingSessionResponse(
                assessment.getAssessmentId(),
                assessment.getCareer().getCareerName(),
                assessment.getStrikeCount(),
                MAX_STRIKES,
                durationMinutes,
                dtos);
    }

    @Transactional(readOnly = true)
    public CodingExecutionResponse runSampleCases(UUID userId, UUID assessmentId, RunCodeRequest request) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        CodingQuestion problem = findAssignedProblem(assessment.getAssessmentId(), request.codingId());
        List<TestCase> sampleCases = testCaseRepository.findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(
                problem.getCodingId());
        if (sampleCases.isEmpty()) {
            throw new IllegalArgumentException("No sample test cases configured for this problem");
        }

        ExecutionSummary summary = executeAgainstCases(problem, request, sampleCases);
        return new CodingExecutionResponse(
                problem.getCodingId(),
                request.language(),
                summary.overallStatus(),
                summary.passedCount(),
                summary.totalCount(),
                BigDecimal.ZERO,
                assessment.getCodingScore(),
                assessment.getTotalScore(),
                summary.results());
    }

    @Transactional(readOnly = true)
    public CodingProblemDto getPracticeProblem(Long codingId) {
        CodingQuestion problem = codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding problem not found"));
        return toProblemDto(problem, 1);
    }

    @Transactional(readOnly = true)
    public CodingExecutionResponse executePracticeProblem(
            Long codingId, String language, String code, boolean sampleOnly) {
        CodingQuestion problem = codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding problem not found"));
        List<TestCase> cases = sampleOnly
                ? testCaseRepository.findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(
                        problem.getCodingId())
                : testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(problem.getCodingId());
        if (cases.isEmpty()) {
            throw new IllegalArgumentException("No test cases configured for this coding problem");
        }
        RunCodeRequest request = new RunCodeRequest(problem.getCodingId(), language, code);
        ExecutionSummary summary = executeAgainstCases(problem, request, cases);
        BigDecimal pct = summary.totalCount() > 0
                ? BigDecimal.valueOf(summary.passedCount())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(summary.totalCount()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        List<TestCaseRunResultDto> results = sampleOnly ? summary.results() : sanitizeHidden(summary.results());
        return new CodingExecutionResponse(
                problem.getCodingId(),
                language,
                summary.overallStatus(),
                summary.passedCount(),
                summary.totalCount(),
                pct,
                null,
                null,
                results);
    }

    @Transactional
    public CodingQuestion saveVerifiedPracticeProblem(
            Topic topic,
            String title,
            com.careercompass.assessment.Difficulty difficulty,
            String problemStatement,
            String inputFormat,
            String outputFormat,
            String constraints,
            Map<String, String> starterCode,
            List<TestCase> verifiedCases) {
        CodingQuestion saved = codingQuestionRepository.save(CodingQuestion.builder()
                .topic(topic)
                .title(title != null && title.length() > 255 ? title.substring(0, 255) : title)
                .difficulty(difficulty != null ? difficulty : com.careercompass.assessment.Difficulty.EASY)
                .problemStatement(problemStatement)
                .inputFormat(inputFormat != null ? inputFormat : "Standard input")
                .outputFormat(outputFormat != null ? outputFormat : "Standard output")
                .constraints(constraints)
                .starterCode(starterCode != null ? starterCode : Map.of())
                .timeLimitMs(2000)
                .memoryLimitMb(256)
                .points(10)
                .assessmentMode(AssessmentMode.CODE_EXECUTION)
                .evaluationMode(EvaluationMode.PISTON_CONSOLE)
                .active(false)
                .build());

        for (TestCase tc : verifiedCases) {
            testCaseRepository.save(TestCase.builder()
                    .codingQuestion(saved)
                    .inputData(tc.getInputData())
                    .expectedOutput(tc.getExpectedOutput())
                    .hidden(tc.isHidden())
                    .build());
        }
        return saved;
    }

    public List<TestCase> verifyTestCasesWithPython(String pythonCode, List<TestCase> candidateCases) {
        return verifyTestCasesWithPython(pythonCode, null, candidateCases);
    }

    public List<TestCase> verifyTestCasesWithPython(
            String pythonCode, String pythonDriverTemplate, List<TestCase> candidateCases) {
        if (pythonCode == null || pythonCode.isBlank() || candidateCases.isEmpty()) {
            return List.of();
        }
        Map<String, String> starterWithDriver =
                (pythonDriverTemplate != null && pythonDriverTemplate.contains("{{USER_CODE}}"))
                        ? Map.of("__driver_python", pythonDriverTemplate)
                        : Map.of();
        CodingQuestion transientProblem = CodingQuestion.builder()
                .codingId(-1L)
                .evaluationMode(EvaluationMode.PISTON_CONSOLE)
                .timeLimitMs(2000)
                .starterCode(starterWithDriver)
                .build();
        RunCodeRequest refReq = new RunCodeRequest(-1L, "python", pythonCode);
        ExecutionSummary summary = executeAgainstCases(transientProblem, refReq, candidateCases);
        List<TestCase> verified = new ArrayList<>();
        for (int i = 0; i < candidateCases.size() && i < summary.results().size(); i++) {
            if (summary.results().get(i).passed()) {
                verified.add(candidateCases.get(i));
            }
        }
        return verified;
    }

    public CodingExecutionResponse executeAdHocCases(
            Long codingId, String language, String code, List<TestCase> allCases, boolean sampleOnly) {
        List<TestCase> targetCases =
                sampleOnly ? allCases.stream().filter(tc -> !tc.isHidden()).toList() : allCases;
        if (targetCases.isEmpty()) {
            throw new IllegalArgumentException("No test cases configured for this coding problem");
        }
        CodingQuestion transientProblem = CodingQuestion.builder()
                .codingId(codingId)
                .evaluationMode(EvaluationMode.PISTON_CONSOLE)
                .timeLimitMs(2000)
                .starterCode(Map.of())
                .build();
        RunCodeRequest request = new RunCodeRequest(codingId, language, code);
        ExecutionSummary summary = executeAgainstCases(transientProblem, request, targetCases);
        BigDecimal pct = summary.totalCount() > 0
                ? BigDecimal.valueOf(summary.passedCount())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(summary.totalCount()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        List<TestCaseRunResultDto> results = sampleOnly ? summary.results() : sanitizeHidden(summary.results());
        return new CodingExecutionResponse(
                codingId,
                language,
                summary.overallStatus(),
                summary.passedCount(),
                summary.totalCount(),
                pct,
                null,
                null,
                results);
    }

    private CodingProblemDto toProblemDto(CodingQuestion q, int order) {
        List<SampleTestCaseDto> samples =
                testCaseRepository
                        .findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(q.getCodingId())
                        .stream()
                        .map(tc -> new SampleTestCaseDto(tc.getTestCaseId(), tc.getInputData(), tc.getExpectedOutput()))
                        .toList();

        Map<String, String> visibleStarterCode = new LinkedHashMap<>();
        if (q.getStarterCode() != null) {
            q.getStarterCode().forEach((key, value) -> {
                if (!key.startsWith("__driver_")) {
                    visibleStarterCode.put(key, value);
                }
            });
        }

        return new CodingProblemDto(
                q.getCodingId(),
                order,
                q.getTopic().getSkill().getTechnology().getTechnologyName(),
                q.getTopic().getTopicName(),
                q.getTitle(),
                q.getDifficulty(),
                q.getProblemStatement(),
                q.getInputFormat(),
                q.getOutputFormat(),
                q.getConstraints(),
                visibleStarterCode,
                q.getTimeLimitMs() != null ? q.getTimeLimitMs() : 2000,
                q.getMemoryLimitMb() != null ? q.getMemoryLimitMb() : 256,
                q.getPoints() != null ? q.getPoints() : 10,
                samples);
    }

    private List<TestCaseRunResultDto> sanitizeHidden(List<TestCaseRunResultDto> results) {
        return results.stream()
                .map(r -> r.hidden()
                        ? new TestCaseRunResultDto(
                                r.caseNumber(),
                                true,
                                r.passed(),
                                r.status(),
                                "[Hidden]",
                                "[Hidden]",
                                r.passed() ? "[Matched]" : "[Mismatch]",
                                r.stderr())
                        : r)
                .toList();
    }

    @Transactional
    public CodingExecutionResponse submitCode(UUID userId, UUID assessmentId, RunCodeRequest request) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        CodingQuestion problem = findAssignedProblem(assessment.getAssessmentId(), request.codingId());
        List<TestCase> allCases =
                testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(problem.getCodingId());

        ExecutionSummary summary = executeAgainstCases(problem, request, allCases);

        BigDecimal problemPercentage = summary.totalCount() > 0
                ? BigDecimal.valueOf(summary.passedCount())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(summary.totalCount()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal pointsAwarded = BigDecimal.valueOf(problem.getPoints() != null ? problem.getPoints() : 10)
                .multiply(problemPercentage)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        codingSubmissionRepository.save(CodingSubmission.builder()
                .assessment(assessment)
                .codingQuestion(problem)
                .submittedCode(request.code())
                .language(request.language())
                .testCasesPassed(summary.passedCount())
                .totalTestCases(summary.totalCount())
                .executionStatus(summary.overallStatus())
                .stdout(summary.firstStdout())
                .stderr(summary.firstStderr())
                .scoreAwarded(pointsAwarded)
                .build());

        // Compute overall coding percentage across all assigned coding problems (best submission per problem)
        List<AssessmentQuestion> assignedProblems =
                assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessment.getAssessmentId());
        List<CodingSubmission> submissions =
                codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(
                        assessment.getAssessmentId());

        Map<Long, BigDecimal> bestScoreByProblem = new LinkedHashMap<>();
        for (CodingSubmission sub : submissions) {
            Long cid = sub.getCodingQuestion().getCodingId();
            bestScoreByProblem.merge(cid, sub.getScoreAwarded(), BigDecimal::max);
        }

        int totalMaxPoints = 0;
        BigDecimal totalEarnedPoints = BigDecimal.ZERO;
        for (AssessmentQuestion aq : assignedProblems) {
            CodingQuestion cq =
                    codingQuestionRepository.findById(aq.getCodingQuestionId()).orElse(null);
            int maxPts = cq != null && cq.getPoints() != null ? cq.getPoints() : 10;
            totalMaxPoints += maxPts;
            totalEarnedPoints =
                    totalEarnedPoints.add(bestScoreByProblem.getOrDefault(aq.getCodingQuestionId(), BigDecimal.ZERO));
        }

        BigDecimal codingPercentage = totalMaxPoints > 0
                ? totalEarnedPoints
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalMaxPoints), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal mcqScore = assessment.getMcqScore() != null ? assessment.getMcqScore() : BigDecimal.ZERO;
        BigDecimal combinedTotal =
                mcqScore.add(codingPercentage).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);

        assessment.setCodingScore(codingPercentage);
        assessment.setTotalScore(combinedTotal);
        assessmentRepository.save(assessment);

        List<TestCaseRunResultDto> sanitizedResults = summary.results().stream()
                .map(r -> r.hidden()
                        ? new TestCaseRunResultDto(
                                r.caseNumber(),
                                true,
                                r.passed(),
                                r.status(),
                                "[Hidden]",
                                "[Hidden]",
                                r.passed() ? "[Matched]" : "[Mismatch]",
                                r.stderr())
                        : r)
                .toList();

        return new CodingExecutionResponse(
                problem.getCodingId(),
                request.language(),
                summary.overallStatus(),
                summary.passedCount(),
                summary.totalCount(),
                pointsAwarded,
                assessment.getCodingScore(),
                assessment.getTotalScore(),
                sanitizedResults);
    }

    @Transactional
    public void finishCoding(UUID userId, UUID assessmentId) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        if (assessment.getStatus() == AssessmentStatus.IN_PROGRESS) {
            assessment.setStatus(AssessmentStatus.SUBMITTED);
            assessment.setCompletedAt(java.time.Instant.now());
            assessmentRepository.save(assessment);
        }
        skillGapService.recomputeForAssessment(assessment);
    }

    private List<CodingQuestion> assignCodingProblems(UUID userId, Assessment assessment) {
        List<Long> techIds = userTargetTechnologyRepository.findByUserIdWithTechnology(userId).stream()
                .map(UserTargetTechnology::getTechnology)
                .map(t -> t.getTechnologyId())
                .toList();

        List<CodingQuestion> pool =
                techIds.isEmpty() ? List.of() : codingQuestionRepository.findActiveByTechnologyIds(techIds);
        if (pool.isEmpty() && assessment.getCareer() != null) {
            List<Long> careerTechIds =
                    technologyRepository
                            .findByCareer_CareerIdOrderByTechnologyIdAsc(
                                    assessment.getCareer().getCareerId())
                            .stream()
                            .map(Technology::getTechnologyId)
                            .toList();
            if (!careerTechIds.isEmpty()) {
                pool = codingQuestionRepository.findActiveByTechnologyIds(careerTechIds);
            }
        }
        if (pool.isEmpty()) {
            pool = codingQuestionRepository.findAllActive();
        }
        if (pool.isEmpty()) {
            throw new IllegalArgumentException("No coding questions are available yet");
        }

        Set<Long> previouslyAssigned =
                new HashSet<>(assessmentQuestionRepository.findPreviouslyAssignedCodingIdsByUserId(userId));

        List<CodingQuestion> unseen = new ArrayList<>();
        List<CodingQuestion> seen = new ArrayList<>();
        for (CodingQuestion q : pool) {
            if (previouslyAssigned.contains(q.getCodingId())) {
                seen.add(q);
            } else {
                unseen.add(q);
            }
        }
        Collections.shuffle(unseen);
        Collections.shuffle(seen);

        List<CodingQuestion> selected = new ArrayList<>(MAX_CODING_PROBLEMS);
        for (CodingQuestion q : unseen) {
            if (selected.size() >= MAX_CODING_PROBLEMS) break;
            selected.add(q);
        }
        for (CodingQuestion q : seen) {
            if (selected.size() >= MAX_CODING_PROBLEMS) break;
            selected.add(q);
        }

        int baseOrder = assessmentQuestionRepository
                        .findMcqQuestionsByAssessmentId(assessment.getAssessmentId())
                        .size()
                + 1;
        List<AssessmentQuestion> assigned = new ArrayList<>(selected.size());
        for (int i = 0; i < selected.size(); i++) {
            assigned.add(AssessmentQuestion.builder()
                    .assessment(assessment)
                    .questionType(QuestionType.CODING)
                    .codingQuestionId(selected.get(i).getCodingId())
                    .questionOrder(baseOrder + i)
                    .status(QuestionStatus.UNANSWERED)
                    .build());
        }
        assessmentQuestionRepository.saveAll(assigned);
        return selected;
    }

    private Assessment findOwnedAssessment(UUID userId, UUID assessmentId) {
        return assessmentRepository
                .findByAssessmentIdAndUser_UserId(assessmentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
    }

    private CodingQuestion findAssignedProblem(UUID assessmentId, Long codingId) {
        if (!assessmentQuestionRepository.existsByAssessment_AssessmentIdAndCodingQuestionId(assessmentId, codingId)) {
            throw new IllegalArgumentException("Coding question does not belong to this assessment");
        }
        return codingQuestionRepository
                .findById(codingId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding question not found"));
    }

    private ExecutionSummary executeAgainstCases(CodingQuestion problem, RunCodeRequest request, List<TestCase> cases) {
        if (cases.isEmpty()) {
            throw new IllegalArgumentException("No test cases configured for this problem");
        }

        int timeLimitMs = problem.getTimeLimitMs() != null ? problem.getTimeLimitMs() : 2000;
        String executableCode = buildExecutableCode(problem, request.language(), request.code());
        List<TestCaseRunResultDto> results = new ArrayList<>(cases.size());
        int passedCount = 0;
        String overallStatus = "ACCEPTED";
        String firstStdout = "";
        String firstStderr = "";

        List<CodeExecutionClient.ExecutionOutcome> outcomes = new ArrayList<>(cases.size());
        CodeExecutionClient.ExecutionOutcome firstOutcome = codeExecutionClient.execute(
                request.language(), executableCode, cases.get(0).getInputData(), timeLimitMs);
        outcomes.add(firstOutcome);

        if (!"COMPILE_ERROR".equals(firstOutcome.status()) && cases.size() > 1) {
            List<CompletableFuture<CodeExecutionClient.ExecutionOutcome>> futures = new ArrayList<>(cases.size() - 1);
            for (int i = 1; i < cases.size(); i++) {
                String stdin = cases.get(i).getInputData();
                futures.add(CompletableFuture.supplyAsync(
                        () -> codeExecutionClient.execute(request.language(), executableCode, stdin, timeLimitMs),
                        PISTON_EXECUTOR));
            }
            try {
                for (CompletableFuture<CodeExecutionClient.ExecutionOutcome> future : futures) {
                    outcomes.add(future.join());
                }
            } catch (CompletionException ex) {
                if (ex.getCause() instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw ex;
            }
        }

        for (int i = 0; i < outcomes.size(); i++) {
            TestCase tc = cases.get(i);
            CodeExecutionClient.ExecutionOutcome outcome = outcomes.get(i);

            String actual = outcome.stdout() != null ? outcome.stdout().trim() : "";
            String expected =
                    tc.getExpectedOutput() != null ? tc.getExpectedOutput().trim() : "";
            boolean passed = "ACCEPTED".equals(outcome.status()) && actual.equals(expected);

            if (i == 0) {
                firstStdout = actual;
                firstStderr = outcome.stderr();
            }

            String caseStatus;
            if (!"ACCEPTED".equals(outcome.status())) {
                caseStatus = outcome.status();
                overallStatus = outcome.status();
            } else if (passed) {
                caseStatus = "PASSED";
                passedCount++;
            } else {
                caseStatus = "WRONG_ANSWER";
                if ("ACCEPTED".equals(overallStatus)) {
                    overallStatus = "WRONG_ANSWER";
                }
            }

            results.add(new TestCaseRunResultDto(
                    i + 1, tc.isHidden(), passed, caseStatus, tc.getInputData(), expected, actual, outcome.stderr()));
        }

        return new ExecutionSummary(overallStatus, passedCount, cases.size(), firstStdout, firstStderr, results);
    }

    private String buildExecutableCode(CodingQuestion problem, String language, String userCode) {
        if (problem.getStarterCode() == null || language == null) {
            return userCode;
        }
        String driverKey = "__driver_" + language.trim().toLowerCase(java.util.Locale.ROOT);
        String driverTemplate = problem.getStarterCode().get(driverKey);
        if (driverTemplate == null || !driverTemplate.contains("{{USER_CODE}}")) {
            return userCode;
        }
        return driverTemplate.replace("{{USER_CODE}}", userCode);
    }

    private record ExecutionSummary(
            String overallStatus,
            int passedCount,
            int totalCount,
            String firstStdout,
            String firstStderr,
            List<TestCaseRunResultDto> results) {}
}
