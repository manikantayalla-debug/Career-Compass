package com.careercompass.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.Difficulty;
import com.careercompass.career.Career;
import com.careercompass.career.Skill;
import com.careercompass.career.Technology;
import com.careercompass.career.TechnologyRepository;
import com.careercompass.career.Topic;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.dto.CodingExecutionResponse;
import com.careercompass.coding.dto.CodingSessionResponse;
import com.careercompass.coding.dto.RunCodeRequest;
import com.careercompass.skillgap.SkillGapService;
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
class CodingServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Mock
    private CodingQuestionRepository codingQuestionRepository;

    @Mock
    private TestCaseRepository testCaseRepository;

    @Mock
    private CodingSubmissionRepository codingSubmissionRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private TechnologyRepository technologyRepository;

    @Mock
    private CodeExecutionClient codeExecutionClient;

    @Mock
    private SkillGapService skillGapService;

    @InjectMocks
    private CodingService codingService;

    private CodingQuestion sampleProblem(long id) {
        Technology tech = Technology.builder()
                .technologyId(2L)
                .technologyName("JavaScript")
                .build();
        Skill skill =
                Skill.builder().skillId(1L).technology(tech).skillName("JS").build();
        Topic topic =
                Topic.builder().topicId(1L).skill(skill).topicName("Scope").build();
        return CodingQuestion.builder()
                .codingId(id)
                .topic(topic)
                .title("Even or Odd")
                .difficulty(Difficulty.EASY)
                .problemStatement("Print Even or Odd")
                .inputFormat("N")
                .outputFormat("Even or Odd")
                .starterCode(Map.of("python", "print('Even')"))
                .points(10)
                .active(true)
                .build();
    }

    @Test
    void startOrResumeCoding_requiresCompletedOrExistingAssessment() {
        UUID userId = UUID.randomUUID();
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> codingService.startOrResumeCoding(userId));
    }

    @Test
    void startOrResumeCoding_assignsProblemsAndHidesHiddenTestCases() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Career career = Career.builder()
                .careerId(1L)
                .careerName("Full Stack Web Developer")
                .build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .build();
        CodingQuestion q = sampleProblem(1L);

        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of());
        when(userTargetTechnologyRepository.findByUserIdWithTechnology(userId)).thenReturn(List.of());
        when(codingQuestionRepository.findAllActive()).thenReturn(List.of(q));
        when(assessmentQuestionRepository.findPreviouslyAssignedCodingIdsByUserId(userId))
                .thenReturn(List.of());
        when(assessmentQuestionRepository.findMcqQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of());
        when(testCaseRepository.findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(1L))
                .thenReturn(List.of(TestCase.builder()
                        .testCaseId(10L)
                        .inputData("4")
                        .expectedOutput("Even")
                        .hidden(false)
                        .build()));

        CodingSessionResponse response = codingService.startOrResumeCoding(userId);

        assertEquals(assessmentId, response.assessmentId());
        assertEquals(1, response.problems().size());
        assertEquals(1, response.problems().get(0).sampleTestCases().size());
        verify(assessmentQuestionRepository).saveAll(any());
    }

    @Test
    void submitCode_runsAllCasesSanitizesHiddenAndUpdatesTotalScore() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .mcqScore(new BigDecimal("80.00"))
                .build();
        CodingQuestion q = sampleProblem(1L);
        TestCase sample = TestCase.builder()
                .testCaseId(1L)
                .inputData("4")
                .expectedOutput("Even")
                .hidden(false)
                .build();
        TestCase hidden = TestCase.builder()
                .testCaseId(2L)
                .inputData("7")
                .expectedOutput("Odd")
                .hidden(true)
                .build();

        when(assessmentRepository.findByAssessmentIdAndUser_UserId(assessmentId, userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.existsByAssessment_AssessmentIdAndCodingQuestionId(assessmentId, 1L))
                .thenReturn(true);
        when(codingQuestionRepository.findById(1L)).thenReturn(Optional.of(q));
        when(testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(1L))
                .thenReturn(List.of(sample, hidden));
        when(codeExecutionClient.execute(anyString(), anyString(), anyString(), anyInt()))
                .thenReturn(new CodeExecutionClient.ExecutionOutcome("ACCEPTED", "Even", "", 0))
                .thenReturn(new CodeExecutionClient.ExecutionOutcome("ACCEPTED", "Odd", "", 0));

        AssessmentQuestion aq =
                AssessmentQuestion.builder().codingQuestionId(1L).build();
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(aq));
        when(codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId))
                .thenReturn(List.of(CodingSubmission.builder()
                        .codingQuestion(q)
                        .scoreAwarded(new BigDecimal("10.00"))
                        .build()));

        CodingExecutionResponse result =
                codingService.submitCode(userId, assessmentId, new RunCodeRequest(1L, "python", "print('Even')"));

        assertEquals("ACCEPTED", result.executionStatus());
        assertEquals(2, result.passedCount());
        assertEquals(new BigDecimal("100.00"), result.assessmentCodingScore());
        assertEquals(new BigDecimal("90.00"), result.assessmentTotalScore());
        assertEquals("[Hidden]", result.results().get(1).inputData());
        assertFalse(result.results().get(0).hidden());
        verify(codingSubmissionRepository).save(any(CodingSubmission.class));
    }

    @Test
    void runSampleCases_wrapsLeetCodeDriverWhenPresent() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        Assessment assessment = Assessment.builder().assessmentId(assessmentId).build();
        CodingQuestion q = CodingQuestion.builder()
                .codingId(1L)
                .title("Even or Odd")
                .starterCode(Map.of(
                        "python", "def is_even(n):\n  return 'Even'\n",
                        "__driver_python", "{{USER_CODE}}\nprint(is_even(int(input())))"))
                .build();
        TestCase sample = TestCase.builder()
                .testCaseId(1L)
                .inputData("4")
                .expectedOutput("Even")
                .hidden(false)
                .build();

        when(assessmentRepository.findByAssessmentIdAndUser_UserId(assessmentId, userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.existsByAssessment_AssessmentIdAndCodingQuestionId(assessmentId, 1L))
                .thenReturn(true);
        when(codingQuestionRepository.findById(1L)).thenReturn(Optional.of(q));
        when(testCaseRepository.findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(1L))
                .thenReturn(List.of(sample));
        when(codeExecutionClient.execute(
                        org.mockito.ArgumentMatchers.eq("python"),
                        org.mockito.ArgumentMatchers.contains("print(is_even(int(input())))"),
                        org.mockito.ArgumentMatchers.eq("4"),
                        anyInt()))
                .thenReturn(new CodeExecutionClient.ExecutionOutcome("ACCEPTED", "Even", "", 0));

        CodingExecutionResponse result = codingService.runSampleCases(
                userId, assessmentId, new RunCodeRequest(1L, "python", "def is_even(n):\n  return 'Even'"));

        assertEquals("ACCEPTED", result.executionStatus());
        assertEquals(1, result.passedCount());
    }
}
