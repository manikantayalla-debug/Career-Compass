package com.careercompass.career.dto;

import com.careercompass.career.Technology;

public record TechnologyDto(Long id, String name, String description) {

    public static TechnologyDto from(Technology technology) {
        return new TechnologyDto(
                technology.getTechnologyId(), technology.getTechnologyName(), technology.getDescription());
    }
}
