package com.careercompass.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.careercompass.admin.dto.AddTechnologyRequest;
import com.careercompass.admin.dto.AdminCodingItemDto;
import com.careercompass.admin.dto.AdminContentResponse;
import com.careercompass.admin.dto.AdminDashboardResponse;
import com.careercompass.admin.dto.AdminMcqItemDto;
import com.careercompass.admin.dto.AdminReportsResponse;
import com.careercompass.admin.dto.AdminStudentDetailResponse;
import com.careercompass.admin.dto.AdminStudentItemDto;
import com.careercompass.admin.dto.AdminTestCaseDto;
import com.careercompass.admin.dto.AssessmentTimeLimitsDto;
import com.careercompass.admin.dto.CreateCareerRequest;
import com.careercompass.admin.dto.SaveCodingQuestionRequest;
import com.careercompass.admin.dto.SaveMcqQuestionRequest;
import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.assessment.AssessmentSettingsService;
import com.careercompass.assessment.AssessmentStatus;
import com.careercompass.assessment.AssessmentViolation;
import com.careercompass.assessment.AssessmentViolationRepository;
import com.careercompass.assessment.Difficulty;
import com.careercompass.assessment.McqOption;
import com.careercompass.assessment.McqQuestion;
import com.careercompass.assessment.McqQuestionRepository;
import com.careercompass.assessment.ViolationType;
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
import com.careercompass.coding.CodingQuestion;
import com.careercompass.coding.CodingQuestionRepository;
import com.careercompass.coding.TestCaseRepository;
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
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CareerRepository careerRepository;

    @Mock
    private TechnologyRepository technologyRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private ReadinessResultRepository readinessResultRepository;

    @Mock
    private McqQuestionRepository mcqQuestionRepository;

    @Mock
    private CodingQuestionRepository codingQuestionRepository;

    @Mock
    private TestCaseRepository testCaseRepository;

    @Mock
    private AssessmentViolationRepository assessmentViolationRepository;

    @Mock
    private TopicRepository topicRepository;

    @Mock
    private AssessmentSettingsService assessmentSettingsService;

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private PracticeProgressRepository practiceProgressRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private ProgressService progressService;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getDashboardSummary_aggregatesCountsAverageAndRecentActivity() {
        UUID assessmentId = UUID.randomUUID();
        User student =
                User.builder().fullName("Aarav Sharma").role(Role.STUDENT).build();
        Career career = Career.builder().careerName("Full-Stack Web Developer").build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(student)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .totalScore(BigDecimal.valueOf(78))
                .completedAt(Instant.parse("2026-12-23T10:00:00Z"))
                .build();
        ReadinessResult readiness = ReadinessResult.builder()
                .assessment(assessment)
                .readinessScore(BigDecimal.valueOf(78.4))
                .readinessStatus(ReadinessStatus.ALMOST_READY)
                .build();

        when(userRepository.countByRole(Role.STUDENT)).thenReturn(12L);
        when(careerRepository.count()).thenReturn(4L);
        when(assessmentRepository.countByStatusIn(anyCollection())).thenReturn(9L);
        when(readinessResultRepository.findAverageReadinessScore()).thenReturn(BigDecimal.valueOf(73.6));
        when(assessmentRepository.findTop10ByStatusInOrderByCompletedAtDesc(anyCollection()))
                .thenReturn(List.of(assessment));
        when(readinessResultRepository.findByAssessment_AssessmentId(assessmentId))
                .thenReturn(Optional.of(readiness));

        AdminDashboardResponse response = adminService.getDashboardSummary();

        assertEquals(12L, response.activeStudents());
        assertEquals(4L, response.careerTracks());
        assertEquals(74, response.avgReadiness());
        assertEquals(9L, response.assessmentsTaken());
        assertEquals(1, response.recentActivity().size());
        assertEquals("Aarav Sharma", response.recentActivity().get(0).studentName());
        assertEquals("On Track", response.recentActivity().get(0).readinessStatus());
    }

    @Test
    void getContentSummary_returnsMcqAndCodingCounts() {
        Topic topic = buildTopic("Java", "Collections");
        McqQuestion mcq = McqQuestion.builder()
                .questionId(1L)
                .topic(topic)
                .difficulty(Difficulty.EASY)
                .questionText("Which interface guarantees unique elements?")
                .points(1)
                .active(true)
                .build();
        CodingQuestion coding = CodingQuestion.builder()
                .codingId(10L)
                .topic(topic)
                .title("Two Sum")
                .difficulty(Difficulty.MEDIUM)
                .points(10)
                .active(false)
                .build();

        when(topicRepository.findAllWithHierarchy()).thenReturn(List.of(topic));
        when(mcqQuestionRepository.findAllWithHierarchy()).thenReturn(List.of(mcq));
        when(codingQuestionRepository.findAllWithHierarchy()).thenReturn(List.of(coding));

        AdminContentResponse response = adminService.getContentSummary();

        assertEquals(1L, response.totalMcqCount());
        assertEquals(1L, response.activeMcqCount());
        assertEquals(1L, response.totalCodingCount());
        assertEquals(0L, response.activeCodingCount());
        assertEquals("Java", response.mcqQuestions().get(0).technologyName());
        assertEquals("Two Sum", response.codingQuestions().get(0).title());
    }

    @Test
    void toggleMcqQuestion_flipsActiveState() {
        Topic topic = buildTopic("Java", "Collections");
        McqQuestion mcq = McqQuestion.builder()
                .questionId(5L)
                .topic(topic)
                .difficulty(Difficulty.EASY)
                .questionText("Sample question")
                .points(1)
                .active(true)
                .build();

        when(mcqQuestionRepository.findById(5L)).thenReturn(Optional.of(mcq));
        when(mcqQuestionRepository.save(any(McqQuestion.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminMcqItemDto result = adminService.toggleMcqQuestion(5L);

        assertFalse(result.active());
    }

    @Test
    void getReports_returnsStudentReportsAndViolations() {
        UUID assessmentId = UUID.randomUUID();
        User student = User.builder()
                .fullName("Priya Nair")
                .email("priya@example.edu")
                .role(Role.STUDENT)
                .build();
        Career career = Career.builder().careerName("Java Backend Engineer").build();
        Assessment assessment = Assessment.builder()
                .assessmentId(assessmentId)
                .user(student)
                .career(career)
                .status(AssessmentStatus.SUBMITTED)
                .mcqScore(BigDecimal.valueOf(70))
                .codingScore(BigDecimal.valueOf(80))
                .totalScore(BigDecimal.valueOf(75))
                .strikeCount(1)
                .completedAt(Instant.parse("2026-12-24T10:00:00Z"))
                .build();
        AssessmentViolation violation = AssessmentViolation.builder()
                .violationId(100L)
                .assessment(assessment)
                .violationType(ViolationType.FULLSCREEN_EXIT)
                .strikeNumber(1)
                .loggedAt(Instant.parse("2026-12-24T09:50:00Z"))
                .snapshotData("data:image/webp;base64,abc")
                .build();

        when(assessmentRepository.findAllByStatusInOrderByCompletedAtDesc(anyCollection()))
                .thenReturn(List.of(assessment));
        when(readinessResultRepository.findByAssessment_AssessmentId(assessmentId))
                .thenReturn(Optional.empty());
        when(assessmentViolationRepository.findTop25ByOrderByLoggedAtDesc()).thenReturn(List.of(violation));

        AdminReportsResponse response = adminService.getReports();

        assertEquals(1, response.studentReports().size());
        assertEquals("Priya Nair", response.studentReports().get(0).studentName());
        assertEquals(75, response.studentReports().get(0).readiness());
        assertEquals(1, response.violations().size());
        assertEquals("FULLSCREEN_EXIT", response.violations().get(0).violationType());
    }

    @Test
    void createAndUpdateMcqQuestion_savesAndReturnsDto() {
        Topic topic = buildTopic("Java", "Collections");
        topic.setTopicId(2L);
        List<McqOption> options = List.of(
                new McqOption("A", "List"),
                new McqOption("B", "Set"),
                new McqOption("C", "Map"),
                new McqOption("D", "Queue"));
        SaveMcqQuestionRequest request = new SaveMcqQuestionRequest(
                2L, Difficulty.EASY, "Which guarantees uniqueness?", options, "B", "Set forbids duplicates", 1);

        when(topicRepository.findById(2L)).thenReturn(Optional.of(topic));
        when(mcqQuestionRepository.save(any(McqQuestion.class))).thenAnswer(inv -> {
            McqQuestion q = inv.getArgument(0);
            if (q.getQuestionId() == null) {
                q.setQuestionId(99L);
            }
            return q;
        });

        AdminMcqItemDto created = adminService.createMcqQuestion(request);
        assertEquals(99L, created.questionId());
        assertEquals("B", created.correctOptionId());

        McqQuestion existing =
                McqQuestion.builder().questionId(99L).topic(topic).build();
        when(mcqQuestionRepository.findById(99L)).thenReturn(Optional.of(existing));

        SaveMcqQuestionRequest updateReq = new SaveMcqQuestionRequest(
                2L, Difficulty.MEDIUM, "Updated question?", options, "A", "Updated explanation", 2);
        AdminMcqItemDto updated = adminService.updateMcqQuestion(99L, updateReq);
        assertEquals("Updated question?", updated.questionText());
        assertEquals("MEDIUM", updated.difficulty());
        assertEquals(2, updated.points());
    }

    @Test
    void getAndUpdateTimeLimits_delegatesToSettingsService() {
        when(assessmentSettingsService.getMcqDurationMinutes()).thenReturn(25);
        when(assessmentSettingsService.getCodingDurationMinutes()).thenReturn(45);

        AssessmentTimeLimitsDto result = adminService.updateTimeLimits(new AssessmentTimeLimitsDto(25, 45));

        assertEquals(25, result.mcqDurationMinutes());
        assertEquals(45, result.codingDurationMinutes());
    }

    @Test
    void createCodingQuestion_savesProblemAndTestCases() {
        Topic topic = buildTopic("Java", "Arrays");
        topic.setTopicId(3L);
        SaveCodingQuestionRequest request = new SaveCodingQuestionRequest(
                3L,
                "Sum Array",
                Difficulty.EASY,
                "Return the sum of elements.",
                "n followed by array",
                "integer sum",
                "1 <= n <= 1000",
                java.util.Map.of("python", "def solve(nums):\n    pass"),
                10,
                List.of(new AdminTestCaseDto(null, "1 2 3", "6", false)));

        when(topicRepository.findById(3L)).thenReturn(Optional.of(topic));
        when(codingQuestionRepository.save(any(CodingQuestion.class))).thenAnswer(inv -> {
            CodingQuestion cq = inv.getArgument(0);
            cq.setCodingId(25L);
            return cq;
        });
        when(testCaseRepository.findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(25L))
                .thenReturn(List.of());
        when(testCaseRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        AdminCodingItemDto created = adminService.createCodingQuestion(request);

        assertEquals(25L, created.codingId());
        assertEquals("Sum Array", created.title());
        assertEquals(1, created.testCases().size());
        assertFalse(created.testCases().get(0).hidden());
    }

    @Test
    void getStudents_returnsStudentSummaries() {
        UUID studentId = UUID.randomUUID();
        User student = User.builder()
                .userId(studentId)
                .fullName("Aniket")
                .email("aniket@imcc.edu")
                .prnRollNo("PRN101")
                .role(Role.STUDENT)
                .build();

        when(userRepository.findByRoleOrderByCreatedAtDesc(Role.STUDENT)).thenReturn(List.of(student));
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(studentId))
                .thenReturn(Optional.empty());
        when(assessmentRepository.findByUser_UserIdOrderByStartedAtAsc(studentId))
                .thenReturn(List.of());

        List<AdminStudentItemDto> students = adminService.getStudents();

        assertEquals(1, students.size());
        assertEquals("aniket@imcc.edu", students.get(0).email());
        assertEquals("Not onboarded", students.get(0).careerName());
    }

    @Test
    void resetStudentProgress_deletesProgressAndOnboarding() {
        UUID studentId = UUID.randomUUID();
        User student = User.builder().userId(studentId).role(Role.STUDENT).build();
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        adminService.resetStudentProgress(studentId);

        verify(practiceProgressRepository).deleteByUserId(studentId);
        verify(roadmapRepository).deleteByUserId(studentId);
        verify(assessmentRepository).deleteByUserId(studentId);
        verify(userTargetTechnologyRepository).deleteByUser_UserId(studentId);
        verify(userCareerProfileRepository).deleteByUser_UserId(studentId);
    }

    @Test
    void deleteStudent_rejectsNonStudentAccount() {
        UUID adminId = UUID.randomUUID();
        User admin = User.builder().userId(adminId).role(Role.ADMIN).build();
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class, () -> adminService.deleteStudent(adminId));
    }

    @Test
    void deleteStudent_deletesStudentAccount() {
        UUID studentId = UUID.randomUUID();
        User student = User.builder().userId(studentId).role(Role.STUDENT).build();
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        adminService.deleteStudent(studentId);

        verify(userRepository).delete(student);
    }

    @Test
    void getStudentDetail_returnsProgressAndViolations() {
        UUID studentId = UUID.randomUUID();
        User student = User.builder()
                .userId(studentId)
                .fullName("Aniket")
                .email("aniket@imcc.edu")
                .prnRollNo("PRN101")
                .role(Role.STUDENT)
                .build();
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));
        when(progressService.getResultsProgress(studentId))
                .thenReturn(new ResultsProgressResponse(
                        "Aniket",
                        "aniket@imcc.edu",
                        "Backend Engineer",
                        true,
                        new BigDecimal("60.00"),
                        new BigDecimal("78.00"),
                        new BigDecimal("18.00"),
                        new BigDecimal("78.00"),
                        ReadinessStatus.ALMOST_READY,
                        4,
                        8,
                        50,
                        List.of(),
                        List.of()));
        when(assessmentViolationRepository.findByAssessment_User_UserIdOrderByLoggedAtDesc(studentId))
                .thenReturn(List.of());

        AdminStudentDetailResponse detail = adminService.getStudentDetail(studentId);

        assertEquals(studentId, detail.userId());
        assertEquals("Backend Engineer", detail.careerName());
        assertEquals(50, detail.roadmapCompletionPercentage());
        assertEquals(0, detail.violations().size());
    }

    @Test
    void createCareerTrack_savesCareerTechSkillAndTopic() {
        when(careerRepository.findAllByOrderByCareerIdAsc()).thenReturn(List.of());
        when(careerRepository.save(any(Career.class))).thenAnswer(inv -> {
            Career c = inv.getArgument(0);
            c.setCareerId(10L);
            return c;
        });
        when(technologyRepository.save(any(Technology.class))).thenAnswer(inv -> {
            Technology t = inv.getArgument(0);
            t.setTechnologyId(20L);
            return t;
        });
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(topicRepository.save(any(Topic.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = adminService.createCareerTrack(new CreateCareerRequest(
                "AI Engineer", "Build AI systems", CareerType.TECH, "PyTorch", "Deep learning"));

        assertEquals("AI Engineer", res.name());
        assertEquals(1, res.technologies().size());
        assertEquals("PyTorch", res.technologies().get(0).name());
        verify(topicRepository).save(any(Topic.class));
    }

    @Test
    void addTechnologyToCareer_addsTechAndDefaultTopic() {
        Career career = Career.builder()
                .careerId(10L)
                .careerName("AI Engineer")
                .careerType(CareerType.TECH)
                .build();
        when(careerRepository.findById(10L)).thenReturn(Optional.of(career));
        when(technologyRepository.findByCareer_CareerIdOrderByTechnologyIdAsc(10L))
                .thenReturn(List.of());
        when(technologyRepository.save(any(Technology.class))).thenAnswer(inv -> {
            Technology t = inv.getArgument(0);
            t.setTechnologyId(21L);
            return t;
        });
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(topicRepository.save(any(Topic.class))).thenAnswer(inv -> inv.getArgument(0));

        var tech = adminService.addTechnologyToCareer(
                10L, new AddTechnologyRequest("LangChain", "LLM apps", "Prompt Pipelines"));

        assertEquals("LangChain", tech.name());
        verify(topicRepository).save(any(Topic.class));
    }

    @Test
    void deleteQuestions_deletesMcqAndCodingWithTestCases() {
        McqQuestion mcq = McqQuestion.builder().questionId(5L).build();
        CodingQuestion coding = CodingQuestion.builder().codingId(7L).build();
        when(mcqQuestionRepository.findById(5L)).thenReturn(Optional.of(mcq));
        when(codingQuestionRepository.findById(7L)).thenReturn(Optional.of(coding));

        adminService.deleteMcqQuestion(5L);
        adminService.deleteCodingQuestion(7L);

        verify(mcqQuestionRepository).delete(mcq);
        verify(testCaseRepository).deleteByCodingQuestion_CodingId(7L);
        verify(codingQuestionRepository).delete(coding);
    }

    private Topic buildTopic(String techName, String topicName) {
        Technology tech = new Technology();
        tech.setTechnologyName(techName);
        Skill skill = new Skill();
        skill.setTechnology(tech);
        Topic topic = new Topic();
        topic.setSkill(skill);
        topic.setTopicName(topicName);
        return topic;
    }
}
