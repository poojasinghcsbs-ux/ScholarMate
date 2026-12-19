package com.scholarmate.dto;

import com.scholarmate.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** What a student records about an application. Every field is replaced; null clears it. */
public record UpdateApplicationRequest(
        @NotNull(message = "Choose a status.") ApplicationStatus status,
        LocalDate appliedOn,
        @Size(max = 100, message = "Use at most 100 characters.") String referenceNumber,
        @Size(max = 1000, message = "Use at most 1000 characters.") String notes
) {
}
