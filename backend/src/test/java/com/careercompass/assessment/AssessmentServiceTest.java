package com.careercompass.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.dto.AssessmentResultResponse;
import com.careercompass.assessment.dto.AssessmentSessionResponse;
import com.careercompass.assessment.dto.LogViolationRequest;
import com.careercompass.assessment.dto.SubmitAssessmentRequest;
import com.careercompass.assessment.dto.ViolationResponse;
import com.careercompass.career.Career;
import com.careercompass.career.Skill;
import com.careercompass.career.Technology;
import com.careercompass.career.Topic;
import com.careercompass.career.UserCareerProfile;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnology;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.skillgap.SkillGapService;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssessmentServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Mock
    private McqQuestionRepository mcqQuestionRepository;

    @Mock
    private McqResponseRepository mcqResponseRepository;

    @Mock
    private AssessmentViolationRepository assessmentViolationRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SkillGapService skillGapService;

    @InjectMocks
    private AssessmentService assessmentService;

    private McqQuestion sampleQuestion(long id, String correctOptionId) {
        Technology tech = Technology.builder()
                .technologyId(1L)
                .technologyName("JavaScript")
                .build();
        Skill skill = Skill.builder()
                .skillId(1L)
                .technology(tech)
                .skillName("Closures")
                .build();
        Topic topic =
                Topic.builder().topicId(1L).skill(skill).topicName("Scope").build();
        return McqQuestion.builder()
                .questionId(id)
                .topic(topic)
                .difficulty(Difficulty.EASY)
                .questionText("Sample Q" + id)
                .options(List.of(new McqOption("A", "Opt A"), new McqOption("B", "Opt B")))
                .correctOptionId(correctOptionId)
                .points(1)
                .active(true)
                .build();
    }

    @Test
    void startOrResumeBaseline_prioritizesUnseenQuestions() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        User user = User.builder().userId(userId).build();
        Career career = Career.builder()
                .careerId(1L)
                .careerName("Full Stack Web Developer")
                .build();
        Technology tech = Technology.builder()
                .technologyId(2L)
                .technologyName("JavaScript")
                .build();

        McqQuestion seenQ = sampleQuestion(10L, "A");
        McqQuestion unseenQ = sampleQuestion(11L, "B");

        when(assessmentRepository.findFirstByUser_UserIdAndAssessmentTypeAndStatusOrderByStartedAtDesc(
                        userId, AssessmentType.BASELINE, AssessmentStatus.IN_PROGRESS))
                .thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.of(
                        UserCareerProfile.builder().user(user).career(career).build()));
        when(userTargetTechnologyRepository.findByUserIdWithTechnology(userId))
                .thenReturn(List.of(UserTargetTechnology.builder()
                        .user(user)
                        .technology(tech)
                        .build()));
        when(mcqQuestionRepository.findActiveByTechnologyIds(List.of(2L))).thenReturn(List.of(seenQ, unseenQ));
        when(assessmentQuestionRepository.findPreviouslyAssignedMcqIdsByUserId(userId))
                .thenReturn(List.of(10L));
        when(assessmentRepository.save(any(Assessment.class))).thenAnswer(inv -> {
            Assessment a = inv.getArgument(0);
            a.setAssessmentId(assessmentId);
            return a;
        });

        AssessmentQuestion aq1 = AssessmentQuestion.builder()
                .questionOrder(1)
                .mcqQuestion(unseenQ)
                .build();
        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(aq1));
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of());

        AssessmentSessionResponse response = assessmentService.startOrResumeBaseline(userId);

        assertEquals(assessmentId, response.assessmentId());
        assertEquals(1, response.questions().size());
        assertEquals(11L, response.questions().get(0).questionId());
        verify(assessmentQuestionRepository).saveAll(any());
    }

    @Test
    void logViolation_autoSubmitsAtMaxStrikes() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .assessmentType(AssessmentType.BASELINE)
                .status(AssessmentStatus.IN_PROGRESS)
                .strikeCount(2)
                .build();

        when(assessmentRepository.findByAssessmentIdAndUser_UserId(assessmentId, userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of());
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of());

        ViolationResponse response = assessmentService.logViolation(
                userId, assessmentId, new LogViolationRequest(ViolationType.TAB_BLUR, null));

        assertEquals(3, response.strikeCount());
        assertTrue(response.autoSubmitted());
        assertEquals(AssessmentStatus.AUTO_SUBMITTED_VIOLATION, response.status());
    }

    @Test
    void logViolation_autoSubmitsImmediatelyOnGracePeriodExpired() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .assessmentType(AssessmentType.BASELINE)
                .status(AssessmentStatus.IN_PROGRESS)
                .strikeCount(0)
                .build();

        when(assessmentRepository.findByAssessmentIdAndUser_UserId(assessmentId, userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of());
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of());

        ViolationResponse response = assessmentService.logViolation(
                userId, assessmentId, new LogViolationRequest(ViolationType.GRACE_PERIOD_EXPIRED, null));

        assertEquals(1, response.strikeCount());
        assertTrue(response.autoSubmitted());
        assertEquals(AssessmentStatus.AUTO_SUBMITTED_VIOLATION, response.status());
    }

    @Test
    void submitAssessment_calculatesScorePercentage() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .assessmentType(AssessmentType.BASELINE)
                .status(AssessmentStatus.IN_PROGRESS)
                .build();

        McqQuestion q1 = sampleQuestion(1L, "A");
        McqQuestion q2 = sampleQuestion(2L, "B");
        AssessmentQuestion aq1 =
                AssessmentQuestion.builder().questionOrder(1).mcqQuestion(q1).build();
        AssessmentQuestion aq2 =
                AssessmentQuestion.builder().questionOrder(2).mcqQuestion(q2).build();
        McqResponse r1 = McqResponse.builder()
                .question(q1)
                .selectedOptionId("A")
                .correct(true)
                .build();
        McqResponse r2 = McqResponse.builder()
                .question(q2)
                .selectedOptionId("A")
                .correct(false)
                .build();

        when(assessmentRepository.findByAssessmentIdAndUser_UserId(assessmentId, userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findByAssessment_AssessmentIdAndMcqQuestion_QuestionId(assessmentId, 1L))
                .thenReturn(Optional.of(aq1));
        when(assessmentQuestionRepository.findByAssessment_AssessmentIdAndMcqQuestion_QuestionId(assessmentId, 2L))
                .thenReturn(Optional.of(aq2));
        when(mcqResponseRepository.findByAssessment_AssessmentIdAndQuestion_QuestionId(assessmentId, 1L))
                .thenReturn(Optional.of(r1));
        when(mcqResponseRepository.findByAssessment_AssessmentIdAndQuestion_QuestionId(assessmentId, 2L))
                .thenReturn(Optional.of(r2));
        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(aq1, aq2));
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of(r1, r2));

        AssessmentResultResponse result = assessmentService.submitAssessment(
                userId, assessmentId, new SubmitAssessmentRequest(Map.of(1L, "A", 2L, "A"), false));

        assertEquals(AssessmentStatus.SUBMITTED, result.status());
        assertEquals(2, result.totalQuestions());
        assertEquals(1, result.correctCount());
        assertEquals(new BigDecimal("50.00"), result.mcqScore());
        assertEquals(1, result.breakdown().size());
        assertEquals("JavaScript", result.breakdown().get(0).technologyName());
        assertFalse(result.completedAt() == null);
    }
}
