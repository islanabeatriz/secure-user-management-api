package com.islanacarvalho.userhub.infrastructure.dto.request;

import com.islanacarvalho.userhub.infrastructure.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Partial update: null fields are left unchanged, but fields that are sent must be valid. */
public record UpdateUserDTO(

        @Email(message = "Email must be valid")
        @Pattern(regexp = ".*\\S.*", message = "Email must not be blank")
        @Size(max = 255, message = "Email must have at most 255 characters")
        String email,

        @StrongPassword
        String password,

        @Pattern(regexp = ".*\\S.*", message = "Name must not be blank")
        @Size(max = 100, message = "Name must have at most 100 characters")
        String name
) {
}
