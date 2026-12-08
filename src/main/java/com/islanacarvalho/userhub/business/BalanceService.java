package com.islanacarvalho.userhub.business;

import com.islanacarvalho.userhub.infrastructure.dto.response.TransactionResponseDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.entities.BalanceTransaction;
import com.islanacarvalho.userhub.infrastructure.entities.TransactionType;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import com.islanacarvalho.userhub.infrastructure.exception.InsufficientBalanceException;
import com.islanacarvalho.userhub.infrastructure.exception.UserNotFoundException;
import com.islanacarvalho.userhub.infrastructure.mapper.UserMapper;
import com.islanacarvalho.userhub.infrastructure.repository.BalanceTransactionRepository;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class BalanceService {

    private final UserRepository userRepository;
    private final BalanceTransactionRepository transactionRepository;
    private final Clock clock;

    @Transactional
    public UserResponseDTO credit(Long userId, BigDecimal amount) {
        User user = lockUser(userId);
        user.setBalance(user.getBalance().add(amount));
        record(user, TransactionType.CREDIT, amount);
        return UserMapper.toResponseDTO(user);
    }

    @Transactional
    public UserResponseDTO debit(Long userId, BigDecimal amount) {
        User user = lockUser(userId);
        if (user.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance");
        }
        user.setBalance(user.getBalance().subtract(amount));
        record(user, TransactionType.DEBIT, amount);
        return UserMapper.toResponseDTO(user);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponseDTO> listTransactions(Long userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException("User not found");
        }
        return transactionRepository.findByUserId(userId, pageable).map(UserMapper::toResponseDTO);
    }

    /** The row lock is held until the transaction commits, so read-modify-write is safe. */
    private User lockUser(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private void record(User user, TransactionType type, BigDecimal amount) {
        transactionRepository.save(BalanceTransaction.builder()
                .user(user)
                .type(type)
                .amount(amount)
                .balanceAfter(user.getBalance())
                .createdAt(Instant.now(clock))
                .build());
    }
}
