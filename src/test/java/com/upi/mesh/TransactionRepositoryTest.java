package com.upi.mesh;

import com.upi.mesh.model.Account;
import com.upi.mesh.model.Transaction;
import com.upi.mesh.model.TransactionStatus;
// import com.upi.mesh.domain.Transaction;
// import com.upi.mesh.domain.TransactionStatus;
import com.upi.mesh.repository.AccountRepository;
import com.upi.mesh.repository.TransactionRepository;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.LazyInitializationException;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class TransactionRepositoryTest {   // NOTE: @Transactional jaan-boojhke nahi lagaya

    @Autowired AccountRepository accountRepository;
    @Autowired TransactionRepository transactionRepository;
    @Autowired EntityManagerFactory emf;
    @Autowired PlatformTransactionManager txManager;

    private TransactionTemplate tx;
    private Statistics stats;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(txManager);
        stats = emf.unwrap(SessionFactory.class).getStatistics();

        // FK ki wajah se pehle transactions, phir accounts
        transactionRepository.deleteAllInBatch();
        accountRepository.deleteAllInBatch();

        // 40 ALAG accounts, taaki 20 transactions ke 40 alag sender/receiver hon
        List<Account> accounts = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            accounts.add(accountRepository.save(newAccount(i)));
        }

        for (int i = 0; i < 20; i++) {
            transactionRepository.save(new Transaction(
                    String.format("%064x", i + 1),       // 64 hex chars, har baar unique
                    accounts.get(2 * i),                 // sender
                    accounts.get(2 * i + 1),             // receiver (sender se alag)
                    100L + i,                            // amount_paise > 0
                    "nonce-" + i,                        // nonce BIGINT hai to long kar
                    TransactionStatus.PROCESSING,
                    "bridge-1",
                    Instant.now()));
        }
    }

    // TODO: apne Account ke asli constructor/setters ke hisaab se badal.
    // Zaroori fields (tere context ke mutabik): upi_id, holder_name, balance_paise, status.
    private Account newAccount(int i) {
        return new Account("user" + i + "@upi", "User " + i, 10_000L);
    }

    @Test
    void lazyLoadingCausesNPlusOne() {
        stats.clear();

        tx.executeWithoutResult(status -> {
            List<Transaction> all = transactionRepository.findAll();   // 1 query
            for (Transaction t : all) {
                t.getSender().getUpiId();     // proxy ko asli data chahiye -> 1 query
                t.getReceiver().getUpiId();   // -> 1 query
            }
        });

        long queries = stats.getPrepareStatementCount();
        System.out.println(">>> LAZY findAll: queries = " + queries);
        assertThat(queries).isEqualTo(41);    // 1 + 20 + 20
    }

    @Test
    void joinFetchRemovesNPlusOne() {
        stats.clear();

        tx.executeWithoutResult(status -> {
            List<Transaction> all = transactionRepository.findAllWithAccounts();   // 1 query
            for (Transaction t : all) {
                t.getSender().getUpiId();     // already loaded
                t.getReceiver().getUpiId();
            }
        });

        long queries = stats.getPrepareStatementCount();
        System.out.println(">>> JOIN FETCH: queries = " + queries);
        assertThat(queries).isEqualTo(1);
    }

    @Test
    void lazyProxyOutsideTransactionThrows() {
        List<Transaction> all = transactionRepository.findAll();   // repo ki tx yahin khatam

        assertThatThrownBy(() -> all.get(0).getSender().getUpiId())
                .isInstanceOf(LazyInitializationException.class);
    }

    @Test
    void existsByPacketHashWorks() {
        assertThat(transactionRepository.existsByPacketHash(String.format("%064x", 1))).isTrue();
        assertThat(transactionRepository.existsByPacketHash(String.format("%064x", 9999))).isFalse();
    }

    @Test
    void historyIsFilteredBySender() {
        Long senderId = transactionRepository.findAll().get(0).getSender().getId();

        List<Transaction> history = transactionRepository
                .findBySenderIdOrderByCreatedAtDesc(senderId, PageRequest.of(0, 10));

        assertThat(history).hasSize(1);
    }
}
