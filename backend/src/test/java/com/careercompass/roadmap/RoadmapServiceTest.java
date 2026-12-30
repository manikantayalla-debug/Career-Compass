package com.careercompass.roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.McqQuestionRepository;
import com.careercompass.assessment.McqResponseRepository;
import com.careercompass.career.Career;
import com.careercompass.career.Skill;
import com.careercompass.career.Technology;
import com.careercompass.career.Topic;
import com.careercompass.career.TopicRepository;
import com.careercompass.career.UserCareerProfile;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.career.UserTargetTechnologyRepository;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.CodingService;
import com.careercompass.coding.CodingSubmissionRepository;
import com.careercompass.roadmap.dto.RoadmapResponse;
import com.careercompass.skillgap.PerformanceLevel;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.SkillGap;
import com.careercompass.skillgap.SkillGapRepository;
import com.careercompass.skillgap.SkillGapService;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoadmapServiceTest {

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private RoadmapTopicRepository roadmapTopicRepository;

    @Mock
    private RoadmapTaskRepository roadmapTaskRepository;

    @Mock
    private LearningResourceRepository learningResourceRepository;

    @Mock
    private PracticeProgressRepository practiceProgressRepository;

    @Mock
    private SkillGapRepository skillGapRepository;

    @Mock
    private ReadinessResultRepository readinessResultRepository;

    @Mock
    private SkillGapService skillGapService;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Mock
    private McqQuestionRepository mcqQuestionRepository;

    @Mock
    private McqResponseRepository mcqResponseRepository;

    @Mock
    private CodingSubmissionRepository codingSubmissionRepository;

    @Mock
    private CodingQuestionRepository codingQuestionRepository;

    @Mock
    private CodingService codingService;

    @Mock
    private TopicRepository topicRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoadmapAiClient roadmapAiClient;

    private RoadmapService service;

    @BeforeEach
    void setUp() {
        service = new RoadmapService(
                roadmapRepository,
                roadmapTopicRepository,
                roadmapTaskRepository,
                learningResourceRepository,
                practiceProgressRepository,
                skillGapRepository,
                readinessResultRepository,
                skillGapService,
                assessmentRepository,
                assessmentQuestionRepository,
                mcqQuestionRepository,
                mcqResponseRepository,
                codingSubmissionRepository,
                codingQuestionRepository,
                codingService,
                topicRepository,
                userCareerProfileRepository,
                userTargetTechnologyRepository,
                userRepository,
                roadmapAiClient);
    }

    @Test
    void returnsEmptyRoadmapWhenNoCompletedAssessmentExists() {
        UUID userId = UUID.randomUUID();
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.empty());
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.COMPLETED))
                .thenReturn(Optional.empty());
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.empty());

        RoadmapResponse response = service.getActiveRoadmap(userId);
        assertFalse(response.hasRoadmap());
        assertEquals("Not selected", response.careerName());
    }

    @Test
    void generatesDeterministicFallbackRoadmapWhenAiUnavailable() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        User user =
                User.builder().userId(userId).fullName("Alex").email("a@b.com").build();
        Career career =
                Career.builder().careerId(1L).careerName("Full-Stack Developer").build();
        Technology tech = Technology.builder()
                .technologyId(10L)
                .career(career)
                .technologyName("Java")
                .build();
        Skill skill = Skill.builder()
                .skillId(100L)
                .technology(tech)
                .skillName("Core Java")
                .weightage(2)
                .build();
        Topic weakTopic = Topic.builder()
                .topicId(1000L)
                .skill(skill)
                .topicName("Streams & Lambdas")
                .build();

        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(user)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .build();

        SkillGap gap = SkillGap.builder()
                .gapId(1L)
                .user(user)
                .assessment(assessment)
                .skill(skill)
                .topic(weakTopic)
                .performancePercentage(new BigDecimal("35.00"))
                .performanceLevel(PerformanceLevel.WEAK)
                .build();

        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.of(
                        UserCareerProfile.builder().user(user).career(career).build()));
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.COMPLETED))
                .thenReturn(Optional.empty());
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(1L).build()));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(skillGapRepository.findByAssessmentIdWithDetails(assessmentId)).thenReturn(List.of(gap));
        when(userTargetTechnologyRepository.findByUserIdWithTechnology(userId)).thenReturn(List.of());
        when(codingQuestionRepository.findAllActive()).thenReturn(List.of());
        when(learningResourceRepository.findByTopicIdsWithTopics(List.of(1000L)))
                .thenReturn(List.of());
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of());
        when(codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId))
                .thenReturn(List.of());
        when(readinessResultRepository.findByAssessment_AssessmentId(assessmentId))
                .thenReturn(Optional.empty());
        when(roadmapAiClient.generateRoadmap(any())).thenReturn(Optional.empty());

        UUID roadmapId = UUID.randomUUID();
        when(roadmapRepository.save(any(Roadmap.class))).thenAnswer(inv -> {
            Roadmap r = inv.getArgument(0);
            r.setRoadmapId(roadmapId);
            return r;
        });
        when(roadmapTopicRepository.save(any(RoadmapTopic.class))).thenAnswer(inv -> {
            RoadmapTopic rt = inv.getArgument(0);
            rt.setRoadmapTopicId(55L);
            return rt;
        });
        when(roadmapTaskRepository.save(any(RoadmapTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmapId)).thenReturn(List.of());

        RoadmapResponse response = service.getActiveRoadmap(userId);
        assertTrue(response.hasRoadmap());
        assertEquals(RoadmapService.FALLBACK_MODEL, response.aiModelUsed());
        assertEquals("Full-Stack Developer", response.careerName());
    }

    @Test
    void buildsSteppingStoneTasksAndExcludesFailedProblemId() {
        UUID userId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();
        User user =
                User.builder().userId(userId).fullName("Alex").email("a@b.com").build();
        Career career = Career.builder().careerId(1L).careerName("Backend").build();
        Technology tech = Technology.builder()
                .technologyId(10L)
                .career(career)
                .technologyName("Java")
                .build();
        Skill skill = Skill.builder()
                .skillId(100L)
                .technology(tech)
                .skillName("DSA")
                .weightage(2)
                .build();
        Topic topic = Topic.builder()
                .topicId(1000L)
                .skill(skill)
                .topicName("Hash Tables")
                .build();

        com.careercompass.coding.CodingQuestion failedProblem = com.careercompass.coding.CodingQuestion.builder()
                .codingId(501L)
                .topic(topic)
                .title("Two Sum")
                .difficulty(com.careercompass.assessment.Difficulty.EASY)
                .build();

        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(user)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .build();

        SkillGap gap = SkillGap.builder()
                .gapId(1L)
                .user(user)
                .assessment(assessment)
                .skill(skill)
                .topic(topic)
                .performancePercentage(new BigDecimal("30.00"))
                .performanceLevel(PerformanceLevel.WEAK)
                .build();

        com.careercompass.coding.CodingSubmission tleSub = com.careercompass.coding.CodingSubmission.builder()
                .submissionId(1L)
                .assessment(assessment)
                .codingQuestion(failedProblem)
                .submittedCode("for(int i=0;i<n;i++) for(int j=0;j<n;j++){}")
                .language("java")
                .testCasesPassed(2)
                .totalTestCases(5)
                .executionStatus("TIME_LIMIT_EXCEEDED")
                .build();

        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.of(
                        UserCareerProfile.builder().user(user).career(career).build()));
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.COMPLETED))
                .thenReturn(Optional.empty());
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.of(assessment));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(1L).build()));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(skillGapRepository.findByAssessmentIdWithDetails(assessmentId)).thenReturn(List.of(gap));
        when(userTargetTechnologyRepository.findByUserIdWithTechnology(userId)).thenReturn(List.of());
        when(codingQuestionRepository.findAllActive()).thenReturn(List.of(failedProblem));
        when(learningResourceRepository.findByTopicIdsWithTopics(List.of(1000L)))
                .thenReturn(List.of());
        when(mcqResponseRepository.findByAssessment_AssessmentId(assessmentId)).thenReturn(List.of());
        when(codingSubmissionRepository.findByAssessment_AssessmentIdOrderBySubmissionIdDesc(assessmentId))
                .thenReturn(List.of(tleSub));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(assessmentId))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(501L).build()));
        when(readinessResultRepository.findByAssessment_AssessmentId(assessmentId))
                .thenReturn(Optional.empty());
        when(roadmapAiClient.generateRoadmap(any())).thenReturn(Optional.empty());

        UUID roadmapId = UUID.randomUUID();
        when(roadmapRepository.save(any(Roadmap.class))).thenAnswer(inv -> {
            Roadmap r = inv.getArgument(0);
            r.setRoadmapId(roadmapId);
            return r;
        });
        when(roadmapTopicRepository.save(any(RoadmapTopic.class))).thenAnswer(inv -> {
            RoadmapTopic rt = inv.getArgument(0);
            rt.setRoadmapTopicId(55L);
            return rt;
        });

        List<RoadmapTask> savedTasks = new java.util.ArrayList<>();
        when(roadmapTaskRepository.save(any(RoadmapTask.class))).thenAnswer(inv -> {
            RoadmapTask t = inv.getArgument(0);
            savedTasks.add(t);
            return t;
        });
        when(roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmapId)).thenReturn(List.of());

        service.getActiveRoadmap(userId);

        List<RoadmapTask> codingTasks = savedTasks.stream()
                .filter(t -> t.getTaskType() == RoadmapTaskType.CODING_CHALLENGE)
                .toList();
        assertEquals(2, codingTasks.size());
        assertTrue(codingTasks.stream().noneMatch(t -> t.getCodingQuestion() != null));
        assertTrue(codingTasks.get(0).getTitle().contains("Warm-up"));
        assertTrue(codingTasks.get(1).getTitle().contains("Optimal Complexity"));
    }

    @Test
    void toggleTaskCompletionMarksTopicAndRoadmapCompleted() {
        UUID userId = UUID.randomUUID();
        UUID roadmapId = UUID.randomUUID();
        UUID assessmentId = UUID.randomUUID();

        User user = User.builder().userId(userId).fullName("Alex").build();
        Career career =
                Career.builder().careerId(1L).careerName("Backend Engineer").build();
        Technology tech = Technology.builder()
                .technologyId(10L)
                .career(career)
                .technologyName("Java")
                .build();
        Skill skill = Skill.builder()
                .skillId(100L)
                .technology(tech)
                .skillName("Spring")
                .build();
        Topic topic =
                Topic.builder().topicId(1000L).skill(skill).topicName("JPA").build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(user)
                .career(career)
                .build();

        Roadmap roadmap = Roadmap.builder()
                .roadmapId(roadmapId)
                .user(user)
                .assessment(assessment)
                .aiModelUsed("gemini-2.5-flash")
                .rawAiPayload(Map.of())
                .summary("Focus on JPA")
                .status(RoadmapStatus.ACTIVE)
                .build();

        RoadmapTopic rTopic = RoadmapTopic.builder()
                .roadmapTopicId(77L)
                .roadmap(roadmap)
                .topic(topic)
                .sequenceOrder(1)
                .priority(RoadmapPriority.HIGH)
                .status(RoadmapTopicStatus.PENDING)
                .build();

        RoadmapTask task = RoadmapTask.builder()
                .taskId(99L)
                .roadmapTopic(rTopic)
                .taskType(RoadmapTaskType.READING_RESOURCE)
                .title("Review JPA")
                .completed(false)
                .build();

        when(roadmapTaskRepository.findByIdAndUserId(99L, userId)).thenReturn(Optional.of(task));
        when(roadmapTaskRepository.save(any(RoadmapTask.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roadmapTaskRepository.findByRoadmapTopic_RoadmapTopicIdOrderByTaskIdAsc(77L))
                .thenReturn(List.of(task));
        when(roadmapTopicRepository.save(any(RoadmapTopic.class))).thenAnswer(inv -> inv.getArgument(0));
        when(practiceProgressRepository.findByUser_UserIdAndRoadmapTopic_RoadmapTopicId(userId, 77L))
                .thenReturn(Optional.empty());
        when(practiceProgressRepository.save(any(PracticeProgress.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmapId)).thenReturn(List.of(rTopic));
        when(roadmapRepository.save(any(Roadmap.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.empty());
        when(roadmapTaskRepository.findByRoadmapTopicIds(List.of(77L))).thenReturn(List.of(task));

        RoadmapResponse response = service.toggleTaskCompletion(userId, 99L);

        assertTrue(task.isCompleted());
        assertEquals(RoadmapTopicStatus.COMPLETED, rTopic.getStatus());
        assertEquals(RoadmapStatus.COMPLETED, response.status());
        assertEquals(100, response.completionPercentage());
    }
}
