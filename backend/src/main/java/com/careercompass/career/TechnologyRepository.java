package com.careercompass.career;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechnologyRepository extends JpaRepository<Technology, Long> {

    List<Technology> findAllByOrderByCareer_CareerIdAscTechnologyIdAsc();

    List<Technology> findByCareer_CareerIdOrderByTechnologyIdAsc(Long careerId);

    List<Technology> findByTechnologyIdInAndCareer_CareerId(List<Long> technologyIds, Long careerId);
}
