package com.upi.mesh.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.upi.mesh.model.Account;

import jakarta.persistence.LockModeType;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUpiId(String upiId);

    // SELECT ... FOR UPDATE: row transaction khatam hone tak locked
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.upiId = :upiId")
    Optional<Account> findForUpdate(@Param("upiId") String upiId);
}
