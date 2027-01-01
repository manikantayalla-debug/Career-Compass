package com.careercompass.career;

import com.careercompass.assessment.AssessmentRepository;
import com.careercompass.career.dto.CareerOptionDto;
import com.careercompass.career.dto.CareerSelectionRequest;
import com.careercompass.career.dto.StudentSelectionResponse;
import com.careercompass.career.dto.TechnologyDto;
import com.careercompass.common.exception.ResourceNotFoundException;
import com.careercompass.config.CacheConfig;
import com.careercompass.roadmap.PracticeProgressRepository;
import com.careercompass.roadmap.RoadmapRepository;
import com.careercompass.user.User;
import com.careercompass.user.UserRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CareerService {

    private final CareerRepository careerRepository;
    private final TechnologyRepository technologyRepository;
    private final UserCareerProfileRepository userCareerProfileRepository;
    private final UserTargetTechnologyRepository userTargetTechnologyRepository;
    private final UserRepository userRepository;
    private final AssessmentRepository assessmentRepository;
    private final PracticeProgressRepository practiceProgressRepository;
    private final RoadmapRepository roadmapRepository;

    @Cacheable(cacheNames = CacheConfig.CAREERS_CACHE, key = "'all'")
    @Transactional(readOnly = true)
    public List<CareerOptionDto> getAllCareers() {
        List<Career> careers = careerRepository.findAllByOrderByCareerIdAsc();
        Map<Long, List<TechnologyDto>> techByCareer =
                technologyRepository.findAllByOrderByCareer_CareerIdAscTechnologyIdAsc().stream()
                        .collect(Collectors.groupingBy(
                                t -> t.getCareer().getCareerId(),
                                LinkedHashMap::new,
                                Collectors.mapping(TechnologyDto::from, Collectors.toList())));

        return careers.stream()
                .map(c -> CareerOptionDto.from(c, techByCareer.getOrDefault(c.getCareerId(), List.of())))
                .toList();
    }

    @Cacheable(cacheNames = CacheConfig.USER_SELECTION_CACHE, key = "#userId")
    @Transactional(readOnly = true)
    public StudentSelectionResponse getStudentSelection(UUID userId) {
        boolean locked = assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .isPresent();
        return userCareerProfileRepository
                .findByUser_UserIdAndPrimaryTrue(userId)
                .map(profile -> {
                    Career career = profile.getCareer();
                    List<TechnologyDto> techs =
                            userTargetTechnologyRepository.findByUserIdWithTechnology(userId).stream()
                                    .map(ut -> TechnologyDto.from(ut.getTechnology()))
                                    .toList();
                    return new StudentSelectionResponse(
                            career.getCareerId(),
                            career.getCareerName(),
                            career.getCareerType(),
                            techs,
                            !techs.isEmpty(),
                            locked);
                })
                .orElseGet(StudentSelectionResponse::incomplete);
    }

    @Caching(
            evict = {
                @CacheEvict(cacheNames = CacheConfig.USER_SELECTION_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE, key = "#userId")
            })
    @Transactional
    public StudentSelectionResponse saveStudentSelection(UUID userId, CareerSelectionRequest request) {
        if (assessmentRepository
                .findFirstByUser_UserIdOrderByStartedAtDesc(userId)
                .isPresent()) {
            throw new IllegalArgumentException(
                    "Career selection is locked after starting an assessment. Reset your career track first to switch.");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Career career = careerRepository
                .findById(request.careerId())
                .orElseThrow(() -> new ResourceNotFoundException("Career not found"));

        List<Long> uniqueTechIds = request.technologyIds().stream().distinct().toList();
        List<Technology> technologies =
                technologyRepository.findByTechnologyIdInAndCareer_CareerId(uniqueTechIds, career.getCareerId());

        if (technologies.size() != uniqueTechIds.size()) {
            throw new IllegalArgumentException("One or more selected technologies do not belong to the chosen career");
        }

        userCareerProfileRepository.deleteByUser_UserId(userId);
        userCareerProfileRepository.flush();

        userTargetTechnologyRepository.deleteByUser_UserId(userId);
        userTargetTechnologyRepository.flush();

        userCareerProfileRepository.save(UserCareerProfile.builder()
                .user(user)
                .career(career)
                .primary(true)
                .build());

        List<UserTargetTechnology> targets = technologies.stream()
                .map(tech -> UserTargetTechnology.builder()
                        .user(user)
                        .technology(tech)
                        .build())
                .toList();
        userTargetTechnologyRepository.saveAll(targets);

        List<TechnologyDto> techDtos =
                technologies.stream().map(TechnologyDto::from).toList();
        return new StudentSelectionResponse(
                career.getCareerId(), career.getCareerName(), career.getCareerType(), techDtos, true, false);
    }

    @Caching(
            evict = {
                @CacheEvict(cacheNames = CacheConfig.USER_SELECTION_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#userId"),
                @CacheEvict(cacheNames = CacheConfig.SKILL_GAP_SUMMARY_CACHE, key = "#userId")
            })
    @Transactional
    public StudentSelectionResponse resetStudentSelection(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        practiceProgressRepository.deleteByUserId(user.getUserId());
        roadmapRepository.deleteByUserId(user.getUserId());
        assessmentRepository.deleteByUserId(user.getUserId());
        userTargetTechnologyRepository.deleteByUser_UserId(user.getUserId());
        userCareerProfileRepository.deleteByUser_UserId(user.getUserId());
        return StudentSelectionResponse.incomplete();
    }
}
