package com.scholarmate.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class IndianStateValidator implements ConstraintValidator<IndianState, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isBlank() || IndianStates.ALL.contains(value);
    }
}
