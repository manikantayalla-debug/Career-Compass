package com.careercompass.assessment;

import com.careercompass.assessment.dto.AssessmentResultResponse;
import com.careercompass.assessment.dto.AssessmentSessionResponse;
import com.careercompass.assessment.dto.LatestAssessmentSummaryResponse;
import com.careercompass.assessment.dto.LogViolationRequest;
import com.careercompass.assessment.dto.McqQuestionDto;
import com.careercompass.assessment.dto.SaveAnswerRequest;
import com.careercompass.assessment.dto.SubmitAssessmentRequest;
import com.careercompass.assessment.dto.TechnologyBreakdownDto;
import com.careercompass.assessment.dto.ViolationResponse;
import com.careercompass.career.Topic;
import com.careercompass.career.UserCareerProfile;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnology;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.CacheConfig;
import com.careercompass.skillgap.SkillGapService;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssessmentService {

    static final int MAX_BASELINE_MCQS = 20;
    static final int DEFAULT_DURATION_MINUTES = 20;
    static final int MAX_STRIKES = 3;

    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final McqQuestionRepository mcqQuestionRepository;
    private final McqResponseRepository mcqResponseRepository;
    private final AssessmentViolationRepository assessmentViolationRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final UserRepository userRepository;
    private final SkillGapService skillGapService;
    private final AssessmentSettingsService assessmentSettingsService;

    @Caching(
            evict = {
                @CacheEvict(cacheNames = CacheConfig.USER_SELECTION_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE, key = "#userId")
            })
    @Transactional
    public AssessmentSessionResponse startOrResumeBaseline(UUID userId) {
        return startOrResumeSession(userId, AssessmentType.BASELINE);
    }

    @Caching(
            evict = {
                @CacheEvict(cacheNames = CacheConfig.USER_SELECTION_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE, key = "#userId")
            })
    @Transactional
    public AssessmentSessionResponse startOrResumeReassessment(UUID userId) {
        return startOrResumeSession(userId, AssessmentType.REASSESSMENT);
    }

    private AssessmentSessionResponse startOrResumeSession(UUID userId, AssessmentType assessmentType) {
        Assessment existing = assessmentRepository
                .findFirstByUser_UserIdAndAssessmentTypeAndStatusOrderByStartedAtDesc(
                        userId, assessmentType, AssessmentStatus.IN_PROGRESS)
                .orElse(null);

        if (existing != null) {
            if (existing.getExpiresAt() != null && Instant.now().isAfter(existing.getExpiresAt())) {
                finalizeAssessment(existing, AssessmentStatus.AUTO_SUBMITTED_TIMEOUT);
            } else {
                return buildSessionResponse(existing);
            }
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserCareerProfile profile = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Please complete Career & Technology Selection before starting an assessment"));

        List<UserTargetTechnology> targetTechs = userTargetTechnologyRepository.findByUserIdWithTechnology(userId);
        if (targetTechs.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one technology before starting an assessment");
        }

        List<Long> techIds = targetTechs.stream()
                .map(ut -> ut.getTechnology().getTechnologyId())
                .toList();

        List<McqQuestion> pool = mcqQuestionRepository.findActiveByTechnologyIds(techIds);
        if (pool.isEmpty()) {
            throw new IllegalArgumentException("No MCQ questions are available yet for your selected technologies");
        }

        Set<Long> previouslyAssigned =
                new HashSet<>(assessmentQuestionRepository.findPreviouslyAssignedMcqIdsByUserId(userId));

        List<McqQuestion> unseen = new ArrayList<>();
        List<McqQuestion> seen = new ArrayList<>();
        for (McqQuestion q : pool) {
            if (previouslyAssigned.contains(q.getQuestionId())) {
                seen.add(q);
            } else {
                unseen.add(q);
            }
        }

        List<McqQuestion> selected = new ArrayList<>(MAX_BASELINE_MCQS);
        pickBalancedRoundRobin(unseen, selected, MAX_BASELINE_MCQS);
        if (selected.size() < MAX_BASELINE_MCQS) {
            pickBalancedRoundRobin(seen, selected, MAX_BASELINE_MCQS);
        }

        Instant now = Instant.now();
        int durationMinutes = assessmentSettingsService != null && assessmentSettingsService.getMcqDurationMinutes() > 0
                ? assessmentSettingsService.getMcqDurationMinutes()
                : DEFAULT_DURATION_MINUTES;
        Assessment assessment = assessmentRepository.save(Assessment.builder()
                .user(user)
                .career(profile.getCareer())
                .assessmentType(assessmentType)
                .status(AssessmentStatus.IN_PROGRESS)
                .strikeCount(0)
                .durationMinutes(durationMinutes)
                .startedAt(now)
                .expiresAt(now.plusSeconds(durationMinutes * 60L))
                .build());

        List<AssessmentQuestion> assigned = new ArrayList<>(selected.size());
        for (int i = 0; i < selected.size(); i++) {
            assigned.add(AssessmentQuestion.builder()
                    .assessment(assessment)
                    .questionType(QuestionType.MCQ)
                    .mcqQuestion(selected.get(i))
                    .questionOrder(i + 1)
                    .status(QuestionStatus.UNANSWERED)
                    .build());
        }
        assessmentQuestionRepository.saveAll(assigned);

        return buildSessionResponse(assessment);
    }

    private void pickBalancedRoundRobin(List<McqQuestion> source, List<McqQuestion> target, int limit) {
        if (source.isEmpty() || target.size() >= limit) {
            return;
        }
        List<McqQuestion> shuffled = new ArrayList<>(source);
        Collections.shuffle(shuffled);

        // Group by technology, interleaving EASY/MEDIUM/HARD within each technology
        Map<Long, Deque<McqQuestion>> byTech = new LinkedHashMap<>();
        shuffled.sort(Comparator.comparing(q -> q.getDifficulty().ordinal()));
        for (McqQuestion q : shuffled) {
            Long techId = q.getTopic().getSkill().getTechnology().getTechnologyId();
            byTech.computeIfAbsent(techId, k -> new ArrayDeque<>()).add(q);
        }
        for (Deque<McqQuestion> queue : byTech.values()) {
            List<McqQuestion> ordered = interleaveDifficulties(new ArrayList<>(queue));
            queue.clear();
            queue.addAll(ordered);
        }

        boolean added;
        do {
            added = false;
            for (Deque<McqQuestion> queue : byTech.values()) {
                if (target.size() >= limit) {
                    return;
                }
                if (!queue.isEmpty()) {
                    target.add(queue.pollFirst());
                    added = true;
                }
            }
        } while (added);
    }

    private List<McqQuestion> interleaveDifficulties(List<McqQuestion> techQuestions) {
        Deque<McqQuestion> easy = new ArrayDeque<>();
        Deque<McqQuestion> medium = new ArrayDeque<>();
        Deque<McqQuestion> hard = new ArrayDeque<>();
        for (McqQuestion q : techQuestions) {
            switch (q.getDifficulty()) {
                case EASY -> easy.add(q);
                case MEDIUM -> medium.add(q);
                case HARD -> hard.add(q);
            }
        }
        List<McqQuestion> result = new ArrayList<>(techQuestions.size());
        while (!easy.isEmpty() || !medium.isEmpty() || !hard.isEmpty()) {
            if (!easy.isEmpty()) result.add(easy.pollFirst());
            if (!medium.isEmpty()) result.add(medium.pollFirst());
            if (!hard.isEmpty()) result.add(hard.pollFirst());
        }
        return result;
    }

    @Transactional
    public void saveAnswer(UUID userId, UUID assessmentId, SaveAnswerRequest request) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        ensureInProgress(assessment);

        upsertResponse(
                assessment,
                request.questionId(),
                request.selectedOptionId(),
                request.timeTakenSeconds() != null ? request.timeTakenSeconds() : 0);
    }

    @Transactional
    public ViolationResponse logViolation(UUID userId, UUID assessmentId, LogViolationRequest request) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        if (assessment.getStatus() != AssessmentStatus.IN_PROGRESS) {
            return new ViolationResponse(assessment.getStrikeCount(), MAX_STRIKES, true, assessment.getStatus());
        }

        int nextStrike = assessment.getStrikeCount() + 1;
        assessment.setStrikeCount(nextStrike);

        assessmentViolationRepository.save(AssessmentViolation.builder()
                .assessment(assessment)
                .violationType(request.violationType())
                .strikeNumber(nextStrike)
                .snapshotData(request.snapshotData())
                .build());

        boolean autoSubmitted = false;
        if (nextStrike >= MAX_STRIKES || request.violationType() == ViolationType.GRACE_PERIOD_EXPIRED) {
            finalizeAssessment(assessment, AssessmentStatus.AUTO_SUBMITTED_VIOLATION);
            autoSubmitted = true;
        } else {
            assessmentRepository.save(assessment);
        }

        return new ViolationResponse(nextStrike, MAX_STRIKES, autoSubmitted, assessment.getStatus());
    }

    @Transactional
    public AssessmentResultResponse submitAssessment(UUID userId, UUID assessmentId, SubmitAssessmentRequest request) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        if (assessment.getStatus() != AssessmentStatus.IN_PROGRESS) {
            return buildResultResponse(assessment);
        }

        if (request != null && request.answers() != null) {
            for (Map.Entry<Long, String> entry : request.answers().entrySet()) {
                if (entry.getKey() != null
                        && entry.getValue() != null
                        && !entry.getValue().isBlank()) {
                    upsertResponse(assessment, entry.getKey(), entry.getValue(), 0);
                }
            }
        }

        boolean timedOut = request != null && Boolean.TRUE.equals(request.timedOut());
        AssessmentStatus targetStatus = timedOut ? AssessmentStatus.AUTO_SUBMITTED_TIMEOUT : AssessmentStatus.SUBMITTED;
        return finalizeAssessment(assessment, targetStatus);
    }

    @Transactional(readOnly = true)
    public AssessmentResultResponse getResult(UUID userId, UUID assessmentId) {
        Assessment assessment = findOwnedAssessment(userId, assessmentId);
        if (assessment.getStatus() == AssessmentStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Assessment has not been submitted yet");
        }
        return buildResultResponse(assessment);
    }

    public com.careercompass.admin.dto.AssessmentTimeLimitsDto getTimeLimits() {
        int mcq = assessmentSettingsService != null && assessmentSettingsService.getMcqDurationMinutes() > 0
                ? assessmentSettingsService.getMcqDurationMinutes()
                : DEFAULT_DURATION_MINUTES;
        int coding = assessmentSettingsService != null && assessmentSettingsService.getCodingDurationMinutes() > 0
                ? assessmentSettingsService.getCodingDurationMinutes()
                : AssessmentSettingsService.DEFAULT_CODING_DURATION_MINUTES;
        return new com.careercompass.admin.dto.AssessmentTimeLimitsDto(mcq, coding);
    }

    @Transactional(readOnly = true)
    public LatestAssessmentSummaryResponse getLatestSummary(UUID userId) {
        return assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .map(a -> new LatestAssessmentSummaryResponse(
                        true,
                        a.getAssessmentId(),
                        a.getAssessmentType(),
                        a.getStatus(),
                        a.getMcqScore(),
                        a.getCodingScore(),
                        a.getTotalScore(),
                        a.getStrikeCount(),
                        a.getStartedAt(),
                        a.getCompletedAt()))
                .orElseGet(LatestAssessmentSummaryResponse::none);
    }

    private Assessment findOwnedAssessment(UUID userId, UUID assessmentId) {
        return assessmentRepository
                .findByAssessmentIdAndUser_UserId(assessmentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
    }

    private void ensureInProgress(Assessment assessment) {
        if (assessment.getStatus() != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Assessment has already been submitted");
        }
        if (assessment.getExpiresAt() != null && Instant.now().isAfter(assessment.getExpiresAt())) {
            finalizeAssessment(assessment, AssessmentStatus.AUTO_SUBMITTED_TIMEOUT);
            throw new IllegalArgumentException("Assessment time has expired");
        }
    }

    private void upsertResponse(Assessment assessment, Long questionId, String selectedOptionId, int timeTakenSeconds) {
        AssessmentQuestion aq = assessmentQuestionRepository
                .findByAssessment_AssessmentIdAndMcqQuestion_QuestionId(assessment.getAssessmentId(), questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question does not belong to this assessment"));

        McqQuestion question = aq.getMcqQuestion();
        String trimmedOption = selectedOptionId.trim();
        boolean isCorrect = question.getCorrectOptionId().equalsIgnoreCase(trimmedOption);

        McqResponse response = mcqResponseRepository
                .findByAssessment_AssessmentIdAndQuestion_QuestionId(assessment.getAssessmentId(), questionId)
                .orElseGet(() -> McqResponse.builder()
                        .assessment(assessment)
                        .question(question)
                        .build());

        response.setSelectedOptionId(trimmedOption);
        response.setCorrect(isCorrect);
        response.setTimeTakenSeconds(timeTakenSeconds);
        mcqResponseRepository.save(response);

        aq.setStatus(QuestionStatus.ANSWERED);
        assessmentQuestionRepository.save(aq);
    }

    private AssessmentResultResponse finalizeAssessment(Assessment assessment, AssessmentStatus targetStatus) {
        List<AssessmentQuestion> assigned =
                assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessment.getAssessmentId());
        List<McqResponse> responses = mcqResponseRepository.findByAssessment_AssessmentId(assessment.getAssessmentId());

        Map<Long, McqResponse> responseByQuestionId = new LinkedHashMap<>();
        for (McqResponse r : responses) {
            responseByQuestionId.put(r.getQuestion().getQuestionId(), r);
        }

        int totalPoints = 0;
        int earnedPoints = 0;
        for (AssessmentQuestion aq : assigned) {
            McqQuestion q = aq.getMcqQuestion();
            int pts = q.getPoints() != null ? q.getPoints() : 1;
            totalPoints += pts;
            McqResponse resp = responseByQuestionId.get(q.getQuestionId());
            if (resp != null && resp.isCorrect()) {
                earnedPoints += pts;
            }
        }

        BigDecimal percentage = totalPoints > 0
                ? BigDecimal.valueOf(earnedPoints)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(totalPoints), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        assessment.setMcqScore(percentage);
        assessment.setTotalScore(percentage);
        assessment.setStatus(targetStatus);
        assessment.setCompletedAt(Instant.now());
        assessmentRepository.save(assessment);
        skillGapService.recomputeForAssessment(assessment);

        return buildResultResponse(assessment, assigned, responses);
    }

    private AssessmentResultResponse buildResultResponse(Assessment assessment) {
        List<AssessmentQuestion> assigned =
                assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessment.getAssessmentId());
        List<McqResponse> responses = mcqResponseRepository.findByAssessment_AssessmentId(assessment.getAssessmentId());
        return buildResultResponse(assessment, assigned, responses);
    }

    private AssessmentResultResponse buildResultResponse(
            Assessment assessment, List<AssessmentQuestion> assigned, List<McqResponse> responses) {
        Map<Long, McqResponse> responseByQuestionId = new LinkedHashMap<>();
        for (McqResponse r : responses) {
            responseByQuestionId.put(r.getQuestion().getQuestionId(), r);
        }

        int totalPoints = 0;
        int earnedPoints = 0;
        int correctCount = 0;
        Map<String, int[]> techStats = new LinkedHashMap<>();

        for (AssessmentQuestion aq : assigned) {
            McqQuestion q = aq.getMcqQuestion();
            int pts = q.getPoints() != null ? q.getPoints() : 1;
            totalPoints += pts;

            String techName = q.getTopic().getSkill().getTechnology().getTechnologyName();
            int[] counts = techStats.computeIfAbsent(techName, k -> new int[2]);
            counts[1]++;

            McqResponse resp = responseByQuestionId.get(q.getQuestionId());
            if (resp != null && resp.isCorrect()) {
                correctCount++;
                earnedPoints += pts;
                counts[0]++;
            }
        }

        List<TechnologyBreakdownDto> breakdown = techStats.entrySet().stream()
                .map(entry -> {
                    int correct = entry.getValue()[0];
                    int total = entry.getValue()[1];
                    BigDecimal pct = total > 0
                            ? BigDecimal.valueOf(correct)
                                    .multiply(BigDecimal.valueOf(100))
                                    .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    return new TechnologyBreakdownDto(entry.getKey(), correct, total, pct);
                })
                .toList();

        return new AssessmentResultResponse(
                assessment.getAssessmentId(),
                assessment.getAssessmentType(),
                assessment.getStatus(),
                assigned.size(),
                responses.size(),
                correctCount,
                earnedPoints,
                totalPoints,
                assessment.getMcqScore(),
                assessment.getTotalScore(),
                assessment.getStrikeCount(),
                assessment.getCompletedAt(),
                breakdown);
    }

    private AssessmentSessionResponse buildSessionResponse(Assessment assessment) {
        List<AssessmentQuestion> assigned =
                assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessment.getAssessmentId());
        List<McqResponse> responses = mcqResponseRepository.findByAssessment_AssessmentId(assessment.getAssessmentId());

        Map<Long, String> savedAnswers = new LinkedHashMap<>();
        for (McqResponse r : responses) {
            if (r.getSelectedOptionId() != null) {
                savedAnswers.put(r.getQuestion().getQuestionId(), r.getSelectedOptionId());
            }
        }

        List<McqQuestionDto> questions = assigned.stream()
                .map(aq -> {
                    McqQuestion q = aq.getMcqQuestion();
                    Topic tp = q.getTopic();
                    return new McqQuestionDto(
                            q.getQuestionId(),
                            aq.getQuestionOrder(),
                            tp.getSkill().getTechnology().getTechnologyName(),
                            tp.getSkill().getSkillName(),
                            tp.getTopicName(),
                            q.getDifficulty(),
                            q.getQuestionText(),
                            q.getOptions(),
                            q.getPoints() != null ? q.getPoints() : 1);
                })
                .toList();

        return new AssessmentSessionResponse(
                assessment.getAssessmentId(),
                assessment.getAssessmentType(),
                assessment.getStatus(),
                assessment.getCareer().getCareerName(),
                assessment.getDurationMinutes(),
                assessment.getStrikeCount(),
                MAX_STRIKES,
                assessment.getStartedAt(),
                assessment.getExpiresAt(),
                questions,
                savedAnswers);
    }
}
