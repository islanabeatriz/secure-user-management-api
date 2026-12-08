package com.islanacarvalho.userhub.infrastructure.repository;

import com.islanacarvalho.userhub.infrastructure.entities.BalanceTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BalanceTransactionRepository extends JpaRepository<BalanceTransaction, Long> {

    Page<BalanceTransaction> findByUserId(Long userId, Pageable pageable);

    long countByUserId(Long userId);

    @Modifying
    @Query("delete from BalanceTransaction t where t.user.id = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
