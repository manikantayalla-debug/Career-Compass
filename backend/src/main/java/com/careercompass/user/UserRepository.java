package com.careercompass.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPrnRollNo(String prnRollNo);

    long countByRole(Role role);

    List<User> findByRoleOrderByCreatedAtDesc(Role role);
}
