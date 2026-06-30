package com.edutest.service.security;

import java.util.regex.Pattern;

public final class PasswordPolicyValidator {

    private static final Pattern POLICY =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$");

    private static final String MESSAGE =
            "Password must be at least 8 characters and include an uppercase letter, "
                    + "a lowercase letter, a digit and a special character";

    private PasswordPolicyValidator() {
    }

    public static void validate(String rawPassword) {
        if (rawPassword == null || !POLICY.matcher(rawPassword).matches()) {
            throw new IllegalArgumentException(MESSAGE);
        }
    }
}
