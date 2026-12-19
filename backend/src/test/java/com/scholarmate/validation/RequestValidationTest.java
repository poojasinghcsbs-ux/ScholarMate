package com.scholarmate.validation;

import com.scholarmate.dto.SignupRequest;
import com.scholarmate.dto.StudentProfileRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** The checks on what students send: sign-up and the profile form. */
class RequestValidationTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    @Test
    void aGoodSignupPasses() {
        assertThat(errors(new SignupRequest("Priya Test", "priya@example.test", "Secret2026"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short1", "onlyletters", "1234567890"})
    void passwordsNeedEightCharactersWithALetterAndANumber(String password) {
        assertThat(errors(new SignupRequest("Priya Test", "priya@example.test", password))).containsKey("password");
    }

    @Test
    void signupNeedsARealEmailAndAName() {
        Map<String, String> errors = errors(new SignupRequest(" ", "not-an-email", "Secret2026"));
        assertThat(errors).containsKeys("fullName", "email");
    }

    @Test
    void aProfileWithOnlyANameIsFine() {
        assertThat(errors(profile("Priya Test", null, null, null, null))).isEmpty();
    }

    @Test
    void profileNumbersStayInRange() {
        Map<String, String> errors = errors(profile("Priya Test", null, new BigDecimal("10.5"),
                new BigDecimal("100.01"), -1L));
        assertThat(errors).containsEntry("cgpa", "CGPA must be between 0 and 10")
                .containsEntry("class12Percentage", "Percentage must be between 0 and 100")
                .containsEntry("annualFamilyIncome", "Income cannot be negative");
    }

    @Test
    void cgpaHasAtMostTwoDecimals() {
        assertThat(errors(profile("Priya Test", null, new BigDecimal("8.125"), null, null)))
                .containsEntry("cgpa", "CGPA can have at most 2 decimal places");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Kerala", "Jammu and Kashmir", "Dadra and Nagar Haveli and Daman and Diu"})
    void acceptsEveryStateAsOfficiallySpelled(String state) {
        assertThat(errors(profile("Priya Test", state, null, null, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"kerala", "Orissa", "Bombay", " Kerala"})
    void rejectsOtherSpellingsSoRulesStillMatch(String state) {
        assertThat(errors(profile("Priya Test", state, null, null, null))).containsKey("domicileState");
    }

    @Test
    void listsAll36StatesAndUnionTerritories() {
        assertThat(IndianStates.ALL).hasSize(36).doesNotHaveDuplicates();
    }

    private static StudentProfileRequest profile(String name, String state, BigDecimal cgpa, BigDecimal class12,
                                                 Long income) {
        return new StudentProfileRequest(name, null, null, state, null, null, null, null, null, null, cgpa, null,
                class12, null, income);
    }

    private static Map<String, String> errors(Object request) {
        return VALIDATOR.validate(request).stream().collect(Collectors.toMap(
                v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage, (a, b) -> a));
    }
}
