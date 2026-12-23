package com.careercompass.skillgap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqResponse;
import com.careercompass.assessment.McqResponseRepository;
import com.careercompass.career.Career;
import com.careercompass.career.Skill;
import com.careercompass.career.Technology;
import com.careercompass.career.Topic;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.CodingSubmission;
import com.careercompass.coding.CodingSubmissionRepository;
import com.careercompass.skillgap.dto.SkillGapSummaryResponse;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SkillGapServiceTest {

    @Mock
    private SkillGapRepository skillGapRepository;

    @Mock
    private ReadinessResultRepository readinessResultRepository;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Mock
    private McqResponseRepository mcqResponseRepository;

    @Mock
    private CodingQuestionRepository codingQuestionRepository;

    @Mock
    private CodingSubmissionRepository codingSubmissionRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SkillGapService skillGapService;

    @Test
    void classifyPerformanceAndReadiness_thresholdsMatchSpec() {
        assertEquals(PerformanceLevel.WEAK, SkillGapService.classifyPerformance(new BigDecimal("49.99")));
        assertEquals(PerformanceLevel.AVERAGE, SkillGapService.classifyPerformance(new BigDecimal("50.00")));
        assertEquals(PerformanceLevel.AVERAGE, SkillGapService.classifyPerformance(new BigDecimal("74.99")));
        assertEquals(PerformanceLevel.STRONG, SkillGapService.classifyPerformance(new BigDecimal("75.00")));

        assertEquals(ReadinessStatus.NOT_READY, SkillGapService.classifyReadiness(new BigDecimal("49.99")));
        assertEquals(ReadinessStatus.ALMOST_READY, SkillGapService.classifyReadiness(new BigDecimal("50.00")));
        assertEquals(ReadinessStatus.READY, SkillGapService.classifyReadiness(new BigDecimal("75.00")));
    }

    @Test
    void recomputeForAssessment_combinesMcqAndCodingByTopic() {
        UUID assessmentId = UUID.randomUUID();
        User user = User.builder().userId(UUID.randomUUID()).build();
        Career career = Career.builder()
                .careerId(1L)
                .careerName("Full Stack Web Developer")
                .build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(user)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .build();

        Technology tech = Technology.builder()
                .technologyId(2L)
                .technologyName("JavaScript")
                .build();
        Skill skill = Skill.builder()
                .skillId(1L)
                .technology(tech)
                .skillName("JS Core")
                .weightage(2)
                .build();
        Topic topic =
                Topic.builder().topicId(5L).skill(skill).topicName("Closures").build();

        McqQuestion mcq = McqQuestion.builder().questionId(10L).topic(topic).build();
        AssessmentQuestion aqMcq = AssessmentQuestion.builder().mcqQuestion(mcq).build();
        McqResponse mcqResp = McqResponse.builder().question(mcq).correct(true).build();

        CodingQuestion cq = CodingQuestion.builder().codingId(20L).topic(topic).build();
        AssessmentQuestion aqCoding =
                AssessmentQuestion.builder().codingQuestionId(20L).build();
        CodingSubmission codingSub = CodingSubmission.builder()
                .codingQuestion(cq)
                .testCasesPassed(1)
                .totalTestCases(2)
                .build();

        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(aqMcq));
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of(mcqResp));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(aqCoding));
        when(codingQuestionRepository.findAllById(List.of(20L))).thenReturn(List.of(cq));
        when(codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId))
                .thenReturn(List.of(codingSub));

        skillGapService.recomputeForAssessment(assessment);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SkillGap>> gapsCaptor = ArgumentCaptor.forClass(List.class);
        verify(skillGapRepository).saveAll(gapsCaptor.capture());

        // 100% MCQ * 0.4 + 50% Coding * 0.6 = 70.00% -> AVERAGE
        SkillGap savedGap = gapsCaptor.getValue().get(0);
        assertEquals(new BigDecimal("70.00"), savedGap.getPerformancePercentage());
        assertEquals(PerformanceLevel.AVERAGE, savedGap.getPerformanceLevel());
        verify(readinessResultRepository).save(any(ReadinessResult.class));
    }

    @Test
    void getSkillGapSummary_returnsEmptyWhenNoCompletedAssessment() {
        UUID userId = UUID.randomUUID();
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.empty());
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.empty());

        SkillGapSummaryResponse response = skillGapService.getSkillGapSummary(userId);

        assertFalse(response.hasResults());
        assertEquals(ReadinessStatus.NOT_READY, response.readinessStatus());
    }
}
