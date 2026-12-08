package com.islanacarvalho.userhub.business;

import com.islanacarvalho.userhub.infrastructure.entities.BalanceTransaction;
import com.islanacarvalho.userhub.infrastructure.entities.TransactionType;
import com.islanacarvalho.userhub.infrastructure.entities.User;
import com.islanacarvalho.userhub.infrastructure.exception.InsufficientBalanceException;
import com.islanacarvalho.userhub.infrastructure.exception.UserNotFoundException;
import com.islanacarvalho.userhub.infrastructure.repository.BalanceTransactionRepository;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private BalanceTransactionRepository transactionRepository;
    private BalanceService service;

    @BeforeEach
    void setUp() {
        service = new BalanceService(userRepository, transactionRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void credit_addsAmountAndRecordsTransaction() {
        User user = userWithBalance("10.00");
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));

        var result = service.credit(1L, new BigDecimal("5.50"));

        assertThat(result.balance()).isEqualByComparingTo("15.50");
        BalanceTransaction tx = capturedTransaction();
        assertThat(tx.getType()).isEqualTo(TransactionType.CREDIT);
        assertThat(tx.getAmount()).isEqualByComparingTo("5.50");
        assertThat(tx.getBalanceAfter()).isEqualByComparingTo("15.50");
        assertThat(tx.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void debit_subtractsAmountAndRecordsTransaction() {
        User user = userWithBalance("10.00");
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));

        var result = service.debit(1L, new BigDecimal("10.00"));

        assertThat(result.balance()).isEqualByComparingTo("0.00");
        assertThat(capturedTransaction().getType()).isEqualTo(TransactionType.DEBIT);
    }

    @Test
    void debit_moreThanBalance_throwsAndDoesNotChangeAnything() {
        User user = userWithBalance("10.00");
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.debit(1L, new BigDecimal("10.01")))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(user.getBalance()).isEqualByComparingTo("10.00");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void credit_unknownUser_throws() {
        when(userRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.credit(99L, BigDecimal.ONE)).isInstanceOf(UserNotFoundException.class);
    }

    private BalanceTransaction capturedTransaction() {
        ArgumentCaptor<BalanceTransaction> captor = ArgumentCaptor.forClass(BalanceTransaction.class);
        verify(transactionRepository).save(captor.capture());
        return captor.getValue();
    }

    private static User userWithBalance(String balance) {
        return User.builder().id(1L).email("ana@example.com").name("Ana").password("hash")
                .balance(new BigDecimal(balance)).build();
    }
}
