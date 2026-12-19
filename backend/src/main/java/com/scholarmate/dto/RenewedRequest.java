package com.scholarmate.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RenewedRequest(@NotNull(message = "Enter the date you renewed it.") LocalDate renewedOn) {
}
