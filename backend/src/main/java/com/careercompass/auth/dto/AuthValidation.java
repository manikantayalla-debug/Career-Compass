package com.careercompass.auth.dto;

/** Shared validation constants for authentication request DTOs. */
public final class AuthValidation {

    public static final String EMAIL_REGEX =
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$";

    public static final String EMAIL_MESSAGE = "Email must be valid";

    private AuthValidation() {}
}
