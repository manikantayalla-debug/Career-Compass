package com.careercompass.career.dto;

import com.careercompass.career.CareerType;
import java.util.List;

public record StudentSelectionResponse(
        Long careerId,
        String careerName,
        CareerType careerType,
        List<TechnologyDto> selectedTechnologies,
        boolean onboardingComplete,
        boolean locked) {

    public static StudentSelectionResponse incomplete() {
        return new StudentSelectionResponse(null, null, null, List.of(), false, false);
    }
}
