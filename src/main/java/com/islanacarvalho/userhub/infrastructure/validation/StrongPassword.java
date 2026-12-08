package com.islanacarvalho.userhub.infrastructure.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Password policy: at least 8 characters, at least one letter and one digit,
 * and at most 72 bytes in UTF-8 (BCrypt ignores/rejects anything longer).
 * Null values are considered valid; combine with {@code @NotNull} when required.
 */
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "Password must have 8 to 72 bytes and contain at least one letter and one digit";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
