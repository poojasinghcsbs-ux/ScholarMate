package com.scholarmate.dto;

import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.Gender;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.validation.IndianState;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * The whole profile, sent on every save. A field left out or null is cleared, so the form
 * always sends every field it shows. Only the name is required.
 */
public record StudentProfileRequest(
        @NotBlank(message = "Enter your full name")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String fullName,

        Gender gender,
        SocialCategory category,
        @IndianState String domicileState,
        Boolean hasDisability,
        Boolean minority,

        EducationLevel educationLevel,
        @Size(max = 120, message = "Course must be at most 120 characters") String course,
        @Size(max = 200, message = "Institution must be at most 200 characters") String institution,
        @Min(value = 1, message = "Year of study must be between 1 and 6")
        @Max(value = 6, message = "Year of study must be between 1 and 6")
        Integer yearOfStudy,

        @DecimalMin(value = "0.0", message = "CGPA must be between 0 and 10")
        @DecimalMax(value = "10.0", message = "CGPA must be between 0 and 10")
        @Digits(integer = 2, fraction = 2, message = "CGPA can have at most 2 decimal places")
        BigDecimal cgpa,

        @DecimalMin(value = "0.0", message = "Percentage must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Percentage must be between 0 and 100")
        @Digits(integer = 3, fraction = 2, message = "Percentage can have at most 2 decimal places")
        BigDecimal class10Percentage,

        @DecimalMin(value = "0.0", message = "Percentage must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "Percentage must be between 0 and 100")
        @Digits(integer = 3, fraction = 2, message = "Percentage can have at most 2 decimal places")
        BigDecimal class12Percentage,

        Boolean bpl,

        @PositiveOrZero(message = "Income cannot be negative")
        @Max(value = 1_000_000_000L, message = "Enter the yearly income in rupees")
        Long annualFamilyIncome
) {
}
