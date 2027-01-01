package com.careercompass.coding;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findByCodingQuestion_CodingIdOrderByTestCaseIdAsc(Long codingId);

    List<TestCase> findByCodingQuestion_CodingIdAndHiddenFalseOrderByTestCaseIdAsc(Long codingId);

    void deleteByCodingQuestion_CodingId(Long codingId);
}
