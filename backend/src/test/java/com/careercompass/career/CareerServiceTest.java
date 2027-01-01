package com.careercompass.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.careercompass.assessment.Assessment;
import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.career.dto.CareerSelectionRequest;
import com.careercompass.career.dto.StudentSelectionResponse;
import com.careercompass.roadmap.PracticeProgressRepository;
import com.careercompass.roadmap.RoadmapRepository;
import com.careercompass.user.Role;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CareerServiceTest {

    @Mock
    private CareerRepository careerRepository;

    @Mock
    private TechnologyRepository technologyRepository;

    @Mock
    private UserCareerProfileRepository userCareerProfileRepository;

    @Mock
    private UserTargetTechnologyRepository userTargetTechnologyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private PracticeProgressRepository practiceProgressRepository;

    @Mock
    private RoadmapRepository roadmapRepository;

    @InjectMocks
    private CareerService careerService;

    @Test
    void getStudentSelection_returnsIncompleteWhenNoProfileExists() {
        UUID userId = UUID.randomUUID();
        when(userCareerProfileRepository.findByUser_UserIdAndPrimaryTrue(userId))
                .thenReturn(Optional.empty());

        StudentSelectionResponse response = careerService.getStudentSelection(userId);

        assertFalse(response.onboardingComplete());
        assertNull(response.careerId());
        assertTrue(response.selectedTechnologies().isEmpty());
    }

    @Test
    void saveStudentSelection_persistsCareerAndTechnologies() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .userId(userId)
                .fullName("Aarav")
                .email("aarav@imcc.edu")
                .passwordHash("hash")
                .role(Role.STUDENT)
                .build();
        Career career = Career.builder()
                .careerId(1L)
                .careerName("Web Developer")
                .careerType(CareerType.TECH)
                .build();
        Technology t1 = Technology.builder()
                .technologyId(10L)
                .career(career)
                .technologyName("React")
                .build();
        Technology t2 = Technology.builder()
                .technologyId(11L)
                .career(career)
                .technologyName("SQL")
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(careerRepository.findById(1L)).thenReturn(Optional.of(career));
        when(technologyRepository.findByTechnologyIdInAndCareer_CareerId(List.of(10L, 11L), 1L))
                .thenReturn(List.of(t1, t2));

        StudentSelectionResponse response =
                careerService.saveStudentSelection(userId, new CareerSelectionRequest(1L, List.of(10L, 11L)));

        assertTrue(response.onboardingComplete());
        assertEquals("Web Developer", response.careerName());
        assertEquals(2, response.selectedTechnologies().size());
        verify(userCareerProfileRepository).save(any(UserCareerProfile.class));
        verify(userTargetTechnologyRepository).saveAll(any());
    }

    @Test
    void saveStudentSelection_rejectsTechFromDifferentCareer() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().userId(userId).build();
        Career career =
                Career.builder().careerId(1L).careerName("Web Developer").build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(careerRepository.findById(1L)).thenReturn(Optional.of(career));
        when(technologyRepository.findByTechnologyIdInAndCareer_CareerId(List.of(10L, 99L), 1L))
                .thenReturn(List.of(Technology.builder().technologyId(10L).build()));

        assertThrows(
                IllegalArgumentException.class,
                () -> careerService.saveStudentSelection(userId, new CareerSelectionRequest(1L, List.of(10L, 99L))));
    }

    @Test
    void saveStudentSelection_throwsWhenAssessmentAlreadyStarted() {
        UUID userId = UUID.randomUUID();
        when(assessmentRepository.findFirstByUser_UserIdOrderByStartedAtDesc(userId))
                .thenReturn(Optional.of(Assessment.builder().build()));

        assertThrows(
                IllegalArgumentException.class,
                () -> careerService.saveStudentSelection(userId, new CareerSelectionRequest(1L, List.of(10L))));
    }

    @Test
    void resetStudentSelection_clearsProgressAndReturnsIncomplete() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().userId(userId).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        StudentSelectionResponse response = careerService.resetStudentSelection(userId);

        assertFalse(response.onboardingComplete());
        assertFalse(response.locked());
        assertNull(response.careerId());
        verify(practiceProgressRepository).deleteByUserId(userId);
        verify(roadmapRepository).deleteByUserId(userId);
        verify(assessmentRepository).deleteByUserId(userId);
        verify(userTargetTechnologyRepository).deleteByUser_UserId(userId);
        verify(userCareerProfileRepository).deleteByUser_UserId(userId);
    }
}
