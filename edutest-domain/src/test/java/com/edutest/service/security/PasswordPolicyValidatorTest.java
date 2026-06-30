package com.edutest.service.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyValidatorTest {

    private static final String VALID = "Secret1!";

    @Test
    void acceptsCompliantPassword() {
        assertThatCode(() -> PasswordPolicyValidator.validate(VALID))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTooShort() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate("Aa1!aaa"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Password must be at least 8 characters and include an uppercase letter, a lowercase letter, a digit and a special character");
    }

    @Test
    void rejectsMissingUppercase() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate("secret1!"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingLowercase() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate("SECRET1!"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingDigit() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate("Secret!!"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingSpecialChar() {
        assertThatThrownBy(() -> PasswordPolicyValidator.validate("Secret11"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
