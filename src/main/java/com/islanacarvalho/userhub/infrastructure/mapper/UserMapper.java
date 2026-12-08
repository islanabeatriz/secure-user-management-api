package com.islanacarvalho.userhub.infrastructure.mapper;

import com.islanacarvalho.userhub.infrastructure.dto.response.TransactionResponseDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.entities.BalanceTransaction;
import com.islanacarvalho.userhub.infrastructure.entities.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponseDTO toResponseDTO(User user) {
        return new UserResponseDTO(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.getBalance());
    }

    public static TransactionResponseDTO toResponseDTO(BalanceTransaction transaction) {
        return new TransactionResponseDTO(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getCreatedAt()
        );
    }
}
