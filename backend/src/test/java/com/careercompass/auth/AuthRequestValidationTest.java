package com.careercompass.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.careercompass.auth.dto.LoginRequest;
import com.careercompass.auth.dto.RegisterRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuthRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "student@example.com",
                "user+tag@gmail.com",
                "first.last@sub.domain.co.in",
                "user_name-123@my-company.org",
                "a@b.co",
                "  trimmed.user@imcc.edu  "
            })
    void validEmails_passForLoginAndRegister(String email) {
        LoginRequest login = new LoginRequest(email, "Password123!");
        RegisterRequest register = new RegisterRequest("Aarav Sharma", email, "Password123!", null);

        assertTrue(validator.validate(login).isEmpty(), "Expected valid login email: " + email);
        assertTrue(validator.validate(register).isEmpty(), "Expected valid register email: " + email);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "   ",
                "plainaddress",
                "user@localhost",
                "abc@xyz",
                "user@.com",
                "user@domain.",
                "user@domain..com",
                "user..name@domain.com",
                ".user@domain.com",
                "user.@domain.com",
                "user@-domain.com",
                "user@domain-.com",
                "user@domain.c",
                "user name@domain.com"
            })
    void invalidEmails_failForLoginAndRegister(String email) {
        LoginRequest login = new LoginRequest(email, "Password123!");
        RegisterRequest register = new RegisterRequest("Aarav Sharma", email, "Password123!", null);

        assertFalse(validator.validate(login).isEmpty(), "Expected invalid login email: " + email);
        assertFalse(validator.validate(register).isEmpty(), "Expected invalid register email: " + email);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Abc1!x", "Pass123!", "Str0ng#Pass_2026"})
    void strongPasswords_passForRegister(String password) {
        RegisterRequest register = new RegisterRequest("Aarav Sharma", "aarav@imcc.edu", password, null);

        assertTrue(validator.validate(register).isEmpty(), "Expected valid password: " + password);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Ab1!x", "abcdef", "Abcdef", "Abcde1", "abc123!", "ABC123!", "Abc 123!"})
    void weakPasswords_failForRegister(String password) {
        RegisterRequest register = new RegisterRequest("Aarav Sharma", "aarav@imcc.edu", password, null);

        assertFalse(validator.validate(register).isEmpty(), "Expected invalid password: " + password);
    }
}
