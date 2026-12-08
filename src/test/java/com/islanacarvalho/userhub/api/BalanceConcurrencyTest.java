package com.islanacarvalho.userhub.api;

import com.islanacarvalho.userhub.business.BalanceService;
import com.islanacarvalho.userhub.business.UserService;
import com.islanacarvalho.userhub.infrastructure.entities.Role;
import com.islanacarvalho.userhub.infrastructure.repository.BalanceTransactionRepository;
import com.islanacarvalho.userhub.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/** Regression test: concurrent balance updates used to overwrite each other (lost updates). */
@SpringBootTest
class BalanceConcurrencyTest {

    private static final int OPERATIONS = 50;

    @Autowired
    private UserService userService;
    @Autowired
    private BalanceService balanceService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BalanceTransactionRepository transactionRepository;

    @Test
    void concurrentCredits_areNotLost() throws Exception {
        Long id = newUser();

        runConcurrently(() -> balanceService.credit(id, new BigDecimal("1.00")));

        assertThat(userRepository.findById(id).orElseThrow().getBalance()).isEqualByComparingTo("50.00");
        assertThat(transactionRepository.countByUserId(id)).isEqualTo(OPERATIONS);
    }

    @Test
    void concurrentDebits_neverMakeTheBalanceNegative() throws Exception {
        Long id = newUser();
        balanceService.credit(id, new BigDecimal("10.00"));

        List<Throwable> failures = runConcurrently(() -> balanceService.debit(id, new BigDecimal("1.00")));

        assertThat(userRepository.findById(id).orElseThrow().getBalance()).isEqualByComparingTo("0.00");
        assertThat(failures).hasSize(OPERATIONS - 10);
    }

    private Long newUser() {
        return userService.create("conc-" + UUID.randomUUID() + "@example.com", "Secret123", "Conc", Role.USER).getId();
    }

    private List<Throwable> runConcurrently(Runnable task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < OPERATIONS; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                task.run();
                return null;
            }));
        }
        start.countDown();
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        pool.shutdown();
        return failures;
    }
}
