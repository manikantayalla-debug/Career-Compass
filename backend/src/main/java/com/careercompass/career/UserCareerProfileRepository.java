package com.careercompass.career;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCareerProfileRepository extends JpaRepository<UserCareerProfile, Long> {

    Optional<UserCareerProfile> findByUser_UserIdAndPrimaryTrue(UUID userId);

    void deleteByUser_UserId(UUID userId);
}
