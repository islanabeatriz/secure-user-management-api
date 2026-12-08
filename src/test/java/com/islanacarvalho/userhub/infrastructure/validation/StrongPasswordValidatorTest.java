package com.islanacarvalho.userhub.infrastructure.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StrongPasswordValidatorTest {

    private final StrongPasswordValidator validator = new StrongPasswordValidator();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Secret123", "senhaçã1", "a1234567", "Passw0rd with spaces"})
    void acceptsStrongPasswords(String password) {
        assertThat(validator.isValid(password, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1", "Short1", "onlyletters", "12345678", "        "})
    void rejectsWeakPasswords(String password) {
        assertThat(validator.isValid(password, null)).isFalse();
    }

    @org.junit.jupiter.api.Test
    void rejectsPasswordsLongerThan72Bytes() {
        assertThat(validator.isValid("a1" + "x".repeat(70), null)).isTrue();   // 72 bytes
        assertThat(validator.isValid("a1" + "x".repeat(71), null)).isFalse();  // 73 bytes
        assertThat(validator.isValid("a1" + "ç".repeat(36), null)).isFalse();  // 38 chars, 74 bytes
    }
}
