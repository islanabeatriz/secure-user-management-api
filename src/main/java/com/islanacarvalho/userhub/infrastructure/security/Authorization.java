package com.islanacarvalho.userhub.infrastructure.security;

/** SpEL expressions shared by {@code @PreAuthorize} annotations. */
public final class Authorization {

    public static final String ADMIN = "hasRole('ADMIN')";
    /** The authenticated user is the owner of the resource {@code #id}, or an admin. */
    public static final String SELF_OR_ADMIN = "hasRole('ADMIN') or #id == authentication.principal.id";

    private Authorization() {
    }
}
