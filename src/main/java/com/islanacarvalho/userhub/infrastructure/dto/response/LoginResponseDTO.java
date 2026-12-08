package com.islanacarvalho.userhub.infrastructure.dto.response;

public record LoginResponseDTO(String accessToken, String tokenType, long expiresIn) {
}
