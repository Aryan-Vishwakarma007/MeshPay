package com.upi.mesh.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.upi.mesh.model.Account;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUpiId(String upiId);
    
}
