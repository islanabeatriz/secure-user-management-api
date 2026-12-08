package com.islanacarvalho.userhub.infrastructure.dto.response;

import com.islanacarvalho.userhub.infrastructure.entities.Role;

import java.math.BigDecimal;

public record UserResponseDTO(Long id, String email, String name, Role role, BigDecimal balance) {
}
