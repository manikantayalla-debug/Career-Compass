package com.careercompass.roadmap;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoadmapRepository extends JpaRepository<Roadmap, UUID> {

    Optional<Roadmap> findFirstByUser_UserIdAndStatusOrderByCreatedAtDesc(UUID userId, RoadmapStatus status);

    Optional<Roadmap> findFirstByUser_UserIdOrderByCreatedAtDesc(UUID userId);

    List<Roadmap> findByUser_UserIdAndStatus(UUID userId, RoadmapStatus status);

    @Modifying
    @Query("delete from Roadmap r where r.user.userId = :userId")
    void deleteByUserId(@Param("userId") UUID userId);
}
