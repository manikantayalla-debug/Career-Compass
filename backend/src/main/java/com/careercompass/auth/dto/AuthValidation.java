package com.careercompass.auth.dto;

/** Shared validation constants for authentication request DTOs. */
public final class AuthValidation {

    public static final String EMAIL_REGEX =
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$";

    public static final String EMAIL_MESSAGE = "Email must be valid";

    public static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{6,72}$";

    public static final String PASSWORD_MESSAGE =
            "Password must be at least 6 characters long with uppercase, lowercase, number, special character, and no spaces";

    private AuthValidation() {}
}
