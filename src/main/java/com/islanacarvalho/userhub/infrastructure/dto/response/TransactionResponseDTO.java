package com.islanacarvalho.userhub.infrastructure.dto.response;

import com.islanacarvalho.userhub.infrastructure.entities.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponseDTO(
        Long id,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Instant createdAt
) {
}
