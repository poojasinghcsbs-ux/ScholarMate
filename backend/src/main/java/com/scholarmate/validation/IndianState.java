package com.scholarmate.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The value must be the name of an Indian state or union territory, or empty. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = IndianStateValidator.class)
public @interface IndianState {

    String message() default "Choose a state or union territory from the list";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
