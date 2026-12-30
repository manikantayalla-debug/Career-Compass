package com.careercompass.skillgap;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqResponse;
import com.careercompass.assessment.McqResponseRepository;
import com.careercompass.career.Skill;
import com.careercompass.career.Topic;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.CodingSubmission;
import com.careercompass.coding.CodingSubmissionRepository;
import com.careercompass.config.CacheConfig;
import com.careercompass.skillgap.dto.DashboardResponse;
import com.careercompass.skillgap.dto.SkillGapItemDto;
import com.careercompass.skillgap.dto.SkillGapSummaryResponse;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SkillGapService {

    private static final BigDecimal TARGET_BENCHMARK = new BigDecimal("80.00");

    private final SkillGapRepository skillGapRepository;
    private final ReadinessResultRepository readinessResultRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentQuestionRepository assessmentQuestionRepository;
    private final McqResponseRepository mcqResponseRepository;
    private final CodingQuestionRepository codingQuestionRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final UserRepository userRepository;

    @Caching(
            evict = {
                @CacheEvict(
                        cacheNames = CacheConfig.DASHBOARD_CACHE,
                        key = "#assessment.user.userId",
                        condition =
                                "#assessment != null && #assessment.user != null && #assessment.user.userId != null"),
                @CacheEvict(
                        cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE,
                        key = "#assessment.user.userId",
                        condition =
                                "#assessment != null && #assessment.user != null && #assessment.user.userId != null")
            })
    @Transactional
    public void recomputeForAssessment(Assessment assessment) {
        if (assessment == null || assessment.getAssessmentId() == null) {
            return;
        }
        UUID assessmentId = assessment.getAssessmentId();
        List<AssessmentQuestion> mcqAssigned =
                assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId);
        List<McqResponse> mcqResponses = mcqResponseRepository.findByAssessment_AssessmentId(assessmentId);

        Map<Long, McqResponse> responseByQuestionId = new LinkedHashMap<>();
        for (McqResponse r : mcqResponses) {
            responseByQuestionId.put(r.getQuestion().getQuestionId(), r);
        }

        Map<Long, TopicAccumulator> byTopicId = new LinkedHashMap<>();
        for (AssessmentQuestion aq : mcqAssigned) {
            McqQuestion q = aq.getMcqQuestion();
            Topic tp = q.getTopic();
            TopicAccumulator acc = byTopicId.computeIfAbsent(tp.getTopicId(), k -> new TopicAccumulator(tp));
            acc.mcqTotal++;
            McqResponse resp = responseByQuestionId.get(q.getQuestionId());
            if (resp != null && resp.isCorrect()) {
                acc.mcqCorrect++;
            }
        }

        List<AssessmentQuestion> codingAssigned =
                assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId);
        if (!codingAssigned.isEmpty()) {
            List<Long> codingIds = codingAssigned.stream()
                    .map(AssessmentQuestion::getCodingQuestionId)
                    .toList();
            Map<Long, CodingQuestion> codingMap = new LinkedHashMap<>();
            codingQuestionRepository.findAllById(codingIds).forEach(cq -> codingMap.put(cq.getCodingId(), cq));

            List<CodingSubmission> submissions =
                    codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId);
            Map<Long, BigDecimal> bestPctByCodingId = new LinkedHashMap<>();
            for (CodingSubmission sub : submissions) {
                int total = sub.getTotalTestCases();
                BigDecimal pct = total > 0
                        ? BigDecimal.valueOf(sub.getTestCasesPassed())
                                .multiply(BigDecimal.valueOf(100))
                                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                bestPctByCodingId.merge(sub.getCodingQuestion().getCodingId(), pct, BigDecimal::max);
            }

            for (AssessmentQuestion aq : codingAssigned) {
                CodingQuestion cq = codingMap.get(aq.getCodingQuestionId());
                if (cq == null) continue;
                Topic tp = cq.getTopic();
                TopicAccumulator acc = byTopicId.computeIfAbsent(tp.getTopicId(), k -> new TopicAccumulator(tp));
                acc.codingTotal++;
                acc.codingPctSum =
                        acc.codingPctSum.add(bestPctByCodingId.getOrDefault(cq.getCodingId(), BigDecimal.ZERO));
            }
        }

        skillGapRepository.deleteByAssessment_AssessmentId(assessmentId);
        skillGapRepository.flush();
        readinessResultRepository.deleteByAssessment_AssessmentId(assessmentId);
        readinessResultRepository.flush();

        if (byTopicId.isEmpty()) {
            return;
        }

        List<SkillGap> gaps = new ArrayList<>(byTopicId.size());
        BigDecimal weightedSum = BigDecimal.ZERO;
        int totalWeight = 0;

        for (TopicAccumulator acc : byTopicId.values()) {
            BigDecimal pct = acc.computePercentage();
            PerformanceLevel level = classifyPerformance(pct);
            Skill skill = acc.topic.getSkill();
            int weight = skill.getWeightage() != null ? skill.getWeightage() : 1;

            weightedSum = weightedSum.add(pct.multiply(BigDecimal.valueOf(weight)));
            totalWeight += weight;

            gaps.add(SkillGap.builder()
                    .user(assessment.getUser())
                    .assessment(assessment)
                    .skill(skill)
                    .topic(acc.topic)
                    .performancePercentage(pct)
                    .performanceLevel(level)
                    .build());
        }

        skillGapRepository.saveAll(gaps);

        BigDecimal readinessScore = totalWeight > 0
                ? weightedSum.divide(BigDecimal.valueOf(totalWeight), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        ReadinessStatus readinessStatus = classifyReadiness(readinessScore);

        readinessResultRepository.save(ReadinessResult.builder()
                .user(assessment.getUser())
                .assessment(assessment)
                .readinessScore(readinessScore)
                .readinessStatus(readinessStatus)
                .build());
    }

    @Cacheable(cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE, key = "#userId")
    @Transactional
    public SkillGapSummaryResponse getSkillGapSummary(UUID userId) {
        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse("Not selected");

        Assessment latest = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElse(null);

        if (!isAssessmentFullyCompleted(latest)) {
            return SkillGapSummaryResponse.empty(careerName);
        }

        List<SkillGap> gaps = skillGapRepository.findByAssessmentIdWithDetails(latest.getAssessmentId());
        if (gaps.isEmpty()) {
            recomputeForAssessment(latest);
            gaps = skillGapRepository.findByAssessmentIdWithDetails(latest.getAssessmentId());
        }

        if (gaps.isEmpty()) {
            return SkillGapSummaryResponse.empty(careerName);
        }

        ReadinessResult readiness = readinessResultRepository
                .findByAssessment_AssessmentId(latest.getAssessmentId())
                .orElse(null);

        int weak = 0;
        int average = 0;
        int strong = 0;
        List<SkillGapItemDto> items = new ArrayList<>(gaps.size());
        for (SkillGap sg : gaps) {
            switch (sg.getPerformanceLevel()) {
                case WEAK -> weak++;
                case AVERAGE -> average++;
                case STRONG -> strong++;
            }
            items.add(toDto(sg));
        }

        return new SkillGapSummaryResponse(
                true,
                latest.getAssessmentId(),
                latest.getCareer().getCareerName(),
                readiness != null ? readiness.getReadinessScore() : BigDecimal.ZERO,
                readiness != null ? readiness.getReadinessStatus() : ReadinessStatus.NOT_READY,
                weak,
                average,
                strong,
                items);
    }

    @Cacheable(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId")
    @Transactional
    public DashboardResponse getDashboard(UUID userId) {
        User user = userRepository.findById(userId).orElse(null);
        String studentName = user != null ? user.getFullName() : "Student";
        String email = user != null ? user.getEmail() : "";

        String careerName = userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(p -> p.getCareer().getCareerName())
                .orElse(null);

        List<String> selectedTechnologies = userTargetTechnologyRepository.findByUserIdWithTechnology(userId).stream()
                .map(ut -> ut.getTechnology().getTechnologyName())
                .toList();

        Assessment latest = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .orElse(null);

        if (latest == null) {
            return new DashboardResponse(
                    studentName,
                    email,
                    careerName,
                    selectedTechnologies,
                    false,
                    null,
                    null,
                    null,
                    null,
                    BigDecimal.ZERO,
                    ReadinessStatus.NOT_READY,
                    0,
                    List.of());
        }

        boolean fullyCompleted = isAssessmentFullyCompleted(latest);
        SkillGapSummaryResponse gapSummary =
                fullyCompleted ? getSkillGapSummary(userId) : SkillGapSummaryResponse.empty(careerName);

        List<SkillGapItemDto> topGaps = gapSummary.gaps().stream()
                .filter(g -> g.performanceLevel() != PerformanceLevel.STRONG)
                .limit(4)
                .toList();

        return new DashboardResponse(
                studentName,
                email,
                careerName,
                selectedTechnologies,
                true,
                fullyCompleted ? latest.getStatus() : AssessmentStatus.IN_PROGRESS,
                latest.getMcqScore(),
                latest.getCodingScore(),
                latest.getTotalScore(),
                gapSummary.readinessScore(),
                gapSummary.readinessStatus(),
                gapSummary.weakCount() + gapSummary.averageCount(),
                topGaps);
    }

    private boolean isAssessmentFullyCompleted(Assessment assessment) {
        return assessment != null
                && assessment.getStatus() != AssessmentStatus.IN_PROGRESS
                && !assessmentQuestionRepository
                        .findCodingQuestionsByAssessmentId(assessment.getAssessmentId())
                        .isEmpty();
    }

    private SkillGapItemDto toDto(SkillGap sg) {
        String priorityLabel =
                switch (sg.getPerformanceLevel()) {
                    case WEAK -> "High Priority";
                    case AVERAGE -> "Medium";
                    case STRONG -> "On Track";
                };
        return new SkillGapItemDto(
                sg.getGapId(),
                sg.getSkill().getSkillId(),
                sg.getSkill().getSkillName(),
                sg.getTopic() != null ? sg.getTopic().getTopicId() : null,
                sg.getTopic() != null
                        ? sg.getTopic().getTopicName()
                        : sg.getSkill().getSkillName(),
                sg.getSkill().getTechnology().getTechnologyName(),
                sg.getPerformancePercentage(),
                sg.getPerformanceLevel(),
                TARGET_BENCHMARK.intValue(),
                priorityLabel);
    }

    static PerformanceLevel classifyPerformance(BigDecimal percentage) {
        if (percentage.compareTo(new BigDecimal("50.00")) < 0) {
            return PerformanceLevel.WEAK;
        }
        if (percentage.compareTo(new BigDecimal("75.00")) < 0) {
            return PerformanceLevel.AVERAGE;
        }
        return PerformanceLevel.STRONG;
    }

    static ReadinessStatus classifyReadiness(BigDecimal readinessScore) {
        if (readinessScore.compareTo(new BigDecimal("75.00")) >= 0) {
            return ReadinessStatus.READY;
        }
        if (readinessScore.compareTo(new BigDecimal("50.00")) >= 0) {
            return ReadinessStatus.ALMOST_READY;
        }
        return ReadinessStatus.NOT_READY;
    }

    private static class TopicAccumulator {
        final Topic topic;
        int mcqTotal;
        int mcqCorrect;
        int codingTotal;
        BigDecimal codingPctSum = BigDecimal.ZERO;

        TopicAccumulator(Topic topic) {
            this.topic = topic;
        }

        BigDecimal computePercentage() {
            BigDecimal mcqPct = mcqTotal > 0
                    ? BigDecimal.valueOf(mcqCorrect)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(mcqTotal), 2, RoundingMode.HALF_UP)
                    : null;
            BigDecimal codingPct = codingTotal > 0
                    ? codingPctSum.divide(BigDecimal.valueOf(codingTotal), 2, RoundingMode.HALF_UP)
                    : null;

            if (mcqPct != null && codingPct != null) {
                return mcqPct.multiply(new BigDecimal("0.40"))
                        .add(codingPct.multiply(new BigDecimal("0.60")))
                        .setScale(2, RoundingMode.HALF_UP);
            }
            if (mcqPct != null) {
                return mcqPct;
            }
            return codingPct != null ? codingPct : BigDecimal.ZERO;
        }
    }
}
