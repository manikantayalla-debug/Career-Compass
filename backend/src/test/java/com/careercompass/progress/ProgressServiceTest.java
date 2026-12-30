package com.careercompass.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentQuestion;
import com.careercompass.assessment.AssessmentQuestionRepository;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentType;
import com.careercompass.career.Career;
import com.careercompass.career.Skill;
import com.careercompass.career.Technology;
import com.careercompass.career.Topic;
import com.careercompass.career.UserCareerProfile;
import com.careercompass.career.UserCareerProfileRepository;
import com.careercompass.progress.dto.ReassessmentEligibilityResponse;
import com.careercompass.progress.dto.ResultsProgressResponse;
import com.careercompass.roadmap.Roadmap;
import com.careercompass.roadmap.RoadmapRepository;
import com.careercompass.roadmap.RoadmapStatus;
import com.careercompass.roadmap.RoadmapTask;
import com.careercompass.roadmap.RoadmapTaskRepository;
import com.careercompass.roadmap.RoadmapTopic;
import com.careercompass.roadmap.RoadmapTopicRepository;
import com.careercompass.skillgap.PerformanceLevel;
import com.careercompass.skillgap.ReadinessResult;
import com.careercompass.skillgap.ReadinessResultRepository;
import com.careercompass.skillgap.ReadinessStatus;
import com.careercompass.skillgap.SkillGap;
import com.careercompass.skillgap.SkillGapRepository;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private AssessmentQuestionRepository assessmentQuestionRepository;

    @Mock
    private ReadinessResultRepository readinessResultRepository;

    @Mock
    private SkillGapRepository skillGapRepository;

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private RoadmapTopicRepository roadmapTopicRepository;

    @Mock
    private RoadmapTaskRepository roadmapTaskRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserRepository userRepository;

    private ProgressService service;

    @BeforeEach
    void setUp() {
        service = new ProgressService(
                assessmentRepository,
                assessmentQuestionRepository,
                readinessResultRepository,
                skillGapRepository,
                roadmapRepository,
                roadmapTopicRepository,
                roadmapTaskRepository,
                userCareerProfileRepository,
                userRepository);
    }

    @Test
    void blocksReassessmentWhenRoadmapTasksIncomplete() {
        UUID userId = UUID.randomUUID();
        UUID roadmapId = UUID.randomUUID();
        Career career = Career.builder().careerId(1L).careerName("Java Backend").build();
        User user = User.builder().userId(userId).fullName("Alex").build();

        Assessment baseline = Assessment.builder()
                .assessmentId(UUID.randomUUID())
                .user(user)
                .career(career)
                .assessmentType(AssessmentType.BASELINE)
                .status(AssessmentStatus.SUBMITTED)
                .totalScore(new BigDecimal("60.00"))
                .build();

        Roadmap roadmap = Roadmap.builder()
                .roadmapId(roadmapId)
                .user(user)
                .assessment(baseline)
                .status(RoadmapStatus.ACTIVE)
                .build();

        RoadmapTopic topic =
                RoadmapTopic.builder().roadmapTopicId(10L).roadmap(roadmap).build();
        RoadmapTask doneTask = RoadmapTask.builder()
                .taskId(1L)
                .roadmapTopic(topic)
                .completed(true)
                .build();
        RoadmapTask pendingTask = RoadmapTask.builder()
                .taskId(2L)
                .roadmapTopic(topic)
                .completed(false)
                .build();

        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.of(
                        UserCareerProfile.builder().user(user).career(career).build()));
        when(assessmentRepository.findByUser_UserIdOrderByStartedAtAsc(userId)).thenReturn(List.of(baseline));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(baseline.getAssessmentId()))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(1L).build()));
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE))
                .thenReturn(Optional.of(roadmap));
        when(roadmapTopicRepository.findByRoadmapIdWithHierarchy(roadmapId)).thenReturn(List.of(topic));
        when(roadmapTaskRepository.findByRoadmapTopicIds(List.of(10L))).thenReturn(List.of(doneTask, pendingTask));

        ReassessmentEligibilityResponse res = service.getReassessmentEligibility(userId);
        assertFalse(res.eligible());
        assertEquals(1, res.completedTasks());
        assertEquals(2, res.totalTasks());
        assertEquals(50, res.completionPercentage());
    }

    @Test
    void computesBaselineVsReassessmentDeltas() {
        UUID userId = UUID.randomUUID();
        UUID baseId = UUID.randomUUID();
        UUID reId = UUID.randomUUID();
        User user =
                User.builder().userId(userId).fullName("Alex").email("a@b.com").build();
        Career career = Career.builder().careerId(1L).careerName("Java Backend").build();
        Technology tech = Technology.builder()
                .technologyId(1L)
                .career(career)
                .technologyName("Java")
                .build();
        Skill skill =
                Skill.builder().skillId(1L).technology(tech).skillName("APIs").build();
        Topic topic =
                Topic.builder().topicId(100L).skill(skill).topicName("REST").build();

        Assessment base = Assessment.builder()
                .assessmentId(baseId)
                .user(user)
                .career(career)
                .assessmentType(AssessmentType.BASELINE)
                .status(AssessmentStatus.SUBMITTED)
                .totalScore(new BigDecimal("50.00"))
                .build();
        Assessment re = Assessment.builder()
                .assessmentId(reId)
                .user(user)
                .career(career)
                .assessmentType(AssessmentType.REASSESSMENT)
                .status(AssessmentStatus.SUBMITTED)
                .totalScore(new BigDecimal("80.00"))
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.of(
                        UserCareerProfile.builder().user(user).career(career).build()));
        when(assessmentRepository.findByUser_UserIdOrderByStartedAtAsc(userId)).thenReturn(List.of(base, re));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(baseId))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(1L).build()));
        when(assessmentQuestionRepository.findCodingQuestionsByAssessmentId(reId))
                .thenReturn(List.of(
                        AssessmentQuestion.builder().codingQuestionId(2L).build()));
        when(readinessResultRepository.findByAssessment_AssessmentId(baseId))
                .thenReturn(Optional.of(ReadinessResult.builder()
                        .readinessScore(new BigDecimal("50.00"))
                        .readinessStatus(ReadinessStatus.ALMOST_READY)
                        .build()));
        when(readinessResultRepository.findByAssessment_AssessmentId(reId))
                .thenReturn(Optional.of(ReadinessResult.builder()
                        .readinessScore(new BigDecimal("80.00"))
                        .readinessStatus(ReadinessStatus.READY)
                        .build()));
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(roadmapRepository.findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(userId, RoadmapStatus.COMPLETED))
                .thenReturn(Optional.empty());

        when(skillGapRepository.findByAssessmentIdWithDetails(baseId))
                .thenReturn(List.of(SkillGap.builder()
                        .skill(skill)
                        .topic(topic)
                        .performancePercentage(new BigDecimal("40.00"))
                        .performanceLevel(PerformanceLevel.WEAK)
                        .build()));
        when(skillGapRepository.findByAssessmentIdWithDetails(reId))
                .thenReturn(List.of(SkillGap.builder()
                        .skill(skill)
                        .topic(topic)
                        .performancePercentage(new BigDecimal("85.00"))
                        .performanceLevel(PerformanceLevel.STRONG)
                        .build()));

        ResultsProgressResponse res = service.getResultsProgress(userId);
        assertTrue(res.hasCompletedAssessment());
        assertEquals(new BigDecimal("30.00"), res.scoreDelta());
        assertEquals(ReadinessStatus.READY, res.readinessStatus());
        assertEquals(1, res.topicProgress().size());
        assertEquals(new BigDecimal("45.00"), res.topicProgress().get(0).deltaPercentage());
    }
}
