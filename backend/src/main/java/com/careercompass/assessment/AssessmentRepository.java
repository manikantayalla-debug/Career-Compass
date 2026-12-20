package com.careercompass.assessment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentRepository extends JpaRepository<Assessment, UUID> {

    Optional<Assessment> findFirstByUser_UserIdAndAssessmentTypeAndStatusOrderByStartedAtDesc(
            UUID userId, AssessmentType assessmentType, AssessmentStatus status);

    Optional<Assessment> findFirstByUser_UserIdOrderByStartedAtDesc(UUID userId);

    Optional<Assessment> findByAssessmentIdAndUser_UserId(UUID assessmentId, UUID userId);
}
