package com.careercompass.assessment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentRepository extends JpaRepository<Assessment, UUID> {

    Optional<Assessment> findFirstByUser_UserIdAndAssessmentTypeAndStatusOrderByStartedAtDesc(
            UUID userId, AssessmentType assessmentType, AssessmentStatus status);

    Optional<Assessment> findFirstByUser_UserIdOrderByStartedAtDesc(UUID userId);

    List<Assessment> findByUser_UserIdOrderByStartedAtAsc(UUID userId);

    Optional<Assessment> findByAssessmentIdAndUser_UserId(UUID assessmentId, UUID userId);

    long countByStatusIn(Collection<AssessmentStatus> statuses);

    @EntityGraph(attributePaths = {"user", "career"})
    List<Assessment> findTop10ByStatusInOrderByCompletedAtDesc(Collection<AssessmentStatus> statuses);

    @EntityGraph(attributePaths = {"user", "career"})
    List<Assessment> findAllByStatusInOrderByCompletedAtDesc(Collection<AssessmentStatus> statuses);
}
