package com.careercompass.admin.dto;

import com.careercompass.career.CareerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCareerRequest(
        @NotBlank(message = "Career name is required") @Size(max = 120) String name,
        String description,
        CareerType careerType,
        @NotBlank(message = "Initial technology name is required") @Size(max = 120) String initialTechnologyName,
        String initialTechnologyDescription) {}
