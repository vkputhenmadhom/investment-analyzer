package com.investai.analyzer.model.dto;

import com.investai.analyzer.model.enums.RiskProfile;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserProfileRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Name is required")
    private String name;

    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 100, message = "Age must be realistic")
    private Integer age;

    private RiskProfile riskProfile;

    @Min(value = 1, message = "Investment horizon must be at least 1 year")
    @Max(value = 40, message = "Investment horizon cannot exceed 40 years")
    private Integer investmentHorizonYears;
}
