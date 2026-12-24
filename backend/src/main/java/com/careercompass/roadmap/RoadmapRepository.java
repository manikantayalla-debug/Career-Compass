package com.careercompass.roadmap;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoadmapRepository extends JpaRepository<Roadmap, UUID> {

    Optional<Roadmap> findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(UUID userId, RoadmapStatus status);

    Optional<Roadmap> findFirstByUser_UserIdOrderByCreatedAtDesc(UUID userId);

    List<Roadmap> findByUser_UserIdAndStatus(UUID userId, RoadmapStatus status);
}
