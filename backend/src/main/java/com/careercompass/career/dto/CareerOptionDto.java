package com.careercompass.career.dto;

import com.careercompass.career.Career;
import com.careercompass.career.CareerType;
import java.util.List;

public record CareerOptionDto(
        Long id, String name, String description, CareerType careerType, List<TechnologyDto> technologies) {

    public static CareerOptionDto from(Career career, List<TechnologyDto> technologies) {
        return new CareerOptionDto(
                career.getCareerId(),
                career.getCareerName(),
                career.getDescription(),
                career.getCareerType(),
                technologies);
    }
}
