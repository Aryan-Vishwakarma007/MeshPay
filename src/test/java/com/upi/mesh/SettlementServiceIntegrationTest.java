package com.upi.mesh;

import java.time.Instant;

import com.upi.mesh.service.SettlementCommand;
import com.upi.mesh.service.SettlementOutcome;
import com.upi.mesh.service.SettlementService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.upi.mesh.model.Account;
import com.upi.mesh.repository.AccountRepository;
import com.upi.mesh.repository.TransactionRepository;
import com.upi.mesh.service.SettlementOutcome;
// import com.upi.mesh.service.SettlementService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

// SIRF test DB: ye test saara data delete karta hai
@SpringBootTest(properties = "spring.datasource.url=jdbc:mysql://localhost:3306/upimesh_test")
class SettlementServiceIntegrationTest {

    @Autowired SettlementService service;
    @Autowired AccountRepository accounts;
    @MockitoSpyBean TransactionRepository transactions;   // failure inject karne ke liye

    @BeforeEach
    void setUp() {
        clean();
        accounts.save(new Account("alice@upi", "Alice", 100_000L));
        accounts.save(new Account("bob@upi", "Bob", 20_000L));
    }

    @AfterEach
    void clean() {
        transactions.deleteAll();   // pehle transactions (foreign key)
        accounts.deleteAll();
    }

    @Test
    void happyPath() {
        var result = service.settle(cmd("h1", "bob@upi", 50_000));
        assertEquals(SettlementOutcome.SETTLED, result.outcome());
        assertBalances(50_000, 70_000);
        assertEquals(1, transactions.count());
    }

    @Test
    void insufficientFunds() {
        var result = service.settle(cmd("h2", "bob@upi", 500_000));
        assertEquals(SettlementOutcome.REJECTED_INSUFFICIENT_FUNDS, result.outcome());
        assertBalances(100_000, 20_000);
        assertEquals(1, transactions.count());   // REJECTED row
    }

    @Test
    void unknownAccount() {
        var result = service.settle(cmd("h3", "nobody@upi", 100));
        assertEquals(SettlementOutcome.REJECTED_INVALID_ACCOUNT, result.outcome());
        assertEquals(0, transactions.count());
    }

    @Test
    void selfTransferAndZeroAmount() {
        assertEquals(SettlementOutcome.REJECTED_INVALID_REQUEST,
                service.settle(cmd("h4", "alice@upi", 100)).outcome());
        assertEquals(SettlementOutcome.REJECTED_INVALID_REQUEST,
                service.settle(cmd("h5", "bob@upi", 0)).outcome());
        assertEquals(0, transactions.count());
    }

    @Test
    void ledgerFailureRollsBackEverything() {
        // ledger save pe jhootha failure
        doThrow(new RuntimeException("boom")).when(transactions).saveAndFlush(any());
        assertThrows(RuntimeException.class,
                () -> service.settle(cmd("h6", "bob@upi", 50_000)));
        assertBalances(100_000, 20_000);
        assertEquals(0, transactions.count());
    }

    @Test
    void duplicateHashMovesNoMoney() {
        service.settle(cmd("same", "bob@upi", 10_000));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.settle(cmd("same", "bob@upi", 10_000)));
        assertBalances(90_000, 30_000);   // sirf pehla transfer
        assertEquals(1, transactions.count());
    }

    private SettlementCommand cmd(String hash, String receiver, long paise) {
        return new SettlementCommand(hash, "n-" + hash, "alice@upi",
                receiver, paise, Instant.now(), "bridge-1");
    }

    private void assertBalances(long alice, long bob) {
        assertEquals(alice, accounts.findByUpiId("alice@upi").orElseThrow().getBalancePaise());
        assertEquals(bob, accounts.findByUpiId("bob@upi").orElseThrow().getBalancePaise());
    }
}
