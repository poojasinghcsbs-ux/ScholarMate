package com.scholarmate.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateApplicationRequest(
        @NotNull(message = "Choose a scholarship.") Long scholarshipId,
        @Size(max = 1000, message = "Use at most 1000 characters.") String notes
) {
}
