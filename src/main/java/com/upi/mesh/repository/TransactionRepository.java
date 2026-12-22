package com.upi.mesh.repository;

import com.upi.mesh.model.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    boolean existsByPacketHash(String packetHash);

    List<Transaction> findBySenderIdOrderByCreatedAtDesc(Long senderId, Pageable pageable);

    @Query("select t from Transaction t join fetch t.sender join fetch t.receiver")
    List<Transaction> findAllWithAccounts();
}
