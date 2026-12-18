package com.scholarmate.dto;

import com.scholarmate.entity.StudentProfile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.stream.Stream;

/**
 * The profile with the account's name and email. {@code completedFields} counts the details
 * scholarship rules use, so the page can show how much is left to fill in.
 */
public record StudentProfileResponse(
        String fullName,
        String email,
        String gender,
        String category,
        String domicileState,
        Boolean hasDisability,
        Boolean minority,
        String educationLevel,
        String course,
        String institution,
        Integer yearOfStudy,
        BigDecimal cgpa,
        BigDecimal class10Percentage,
        BigDecimal class12Percentage,
        Boolean bpl,
        Long annualFamilyIncome,
        int completedFields,
        int totalFields,
        LocalDateTime updatedAt
) {

    /** The fields counted for "profile complete". CGPA isn't one: school students don't have it. */
    private static Object[] countedFields(StudentProfile p) {
        return new Object[] {
                p.getGender(), p.getCategory(), p.getDomicileState(), p.getHasDisability(), p.getMinority(),
                p.getEducationLevel(), p.getCourse(), p.getInstitution(), p.getYearOfStudy(),
                p.getClass10Percentage(), p.getClass12Percentage(), p.getBpl(), p.getAnnualFamilyIncome()
        };
    }

    public static final int TOTAL_FIELDS = 13;

    public static int completedFields(StudentProfile p) {
        return (int) Stream.of(countedFields(p))
                .filter(v -> v != null && !(v instanceof String s && s.isBlank()))
                .count();
    }

    public static StudentProfileResponse from(StudentProfile p) {
        return new StudentProfileResponse(
                p.getUser().getFullName(), p.getUser().getEmail(),
                name(p.getGender()), name(p.getCategory()), p.getDomicileState(),
                p.getHasDisability(), p.getMinority(),
                name(p.getEducationLevel()), p.getCourse(), p.getInstitution(), p.getYearOfStudy(),
                p.getCgpa(), p.getClass10Percentage(), p.getClass12Percentage(),
                p.getBpl(), p.getAnnualFamilyIncome(), completedFields(p), TOTAL_FIELDS, p.getUpdatedAt());
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
