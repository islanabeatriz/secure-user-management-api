package com.islanacarvalho.userhub.infrastructure.security;

import com.islanacarvalho.userhub.infrastructure.entities.Role;

/** Principal stored in the SecurityContext for authenticated requests. */
public record AuthenticatedUser(Long id, String email, Role role) {
}
