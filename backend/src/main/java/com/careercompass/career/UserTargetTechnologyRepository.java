package com.careercompass.career;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserTargetTechnologyRepository extends JpaRepository<UserTargetTechnology, Long> {

    @Query(
            "select ut from UserTargetTechnology ut join fetch ut.technology where ut.user.userId = :userId order by ut.id asc")
    List<UserTargetTechnology> findByUserIdWithTechnology(@Param("userId") UUID userId);

    void deleteByUser_UserId(UUID userId);
}
