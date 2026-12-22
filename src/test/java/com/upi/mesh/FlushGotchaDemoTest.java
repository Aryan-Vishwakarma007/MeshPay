package com.upi.mesh;

import com.upi.mesh.model.Account;
import com.upi.mesh.repository.AccountRepository;
import com.upi.mesh.repository.TransactionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import static com.upi.mesh.TestData.account;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FlushGotchaDemoTest {

    private static final String CHK_BALANCE = "chk_balance";
    private static final String BALANCE_FIELD = "balancePaise";

    @Autowired
    AccountRepository accounts;

    @Autowired
    TransactionRepository transactions;

    @BeforeEach
    void clean() {
        transactions.deleteAllInBatch();
        accounts.deleteAllInBatch();
    }

    // BAD: green aata hai, par kuch saabit nahi hua.
    @Test
    void bad_withoutFlush_testIsGreenButProvesNothing() {
        Account a = accounts.saveAndFlush(account("f1@upi", 100));
        ReflectionTestUtils.setField(a, BALANCE_FIELD, -500L);
        // UPDATE memory mein hai, flush nahi hua, rollback ho gaya. DB tak SQL gayi hi nahi.
    }

    // GOOD: flush ne UPDATE ko DB tak pahunchaya, constraint fire hua.
    @Test
    void good_withFlush_dbRejectsNegativeBalanceUpdate() {
        Account a = accounts.saveAndFlush(account("f2@upi", 100));
        ReflectionTestUtils.setField(a, BALANCE_FIELD, -500L);

        assertThatThrownBy(() -> accounts.flush())
                .hasStackTraceContaining(CHK_BALANCE);
    }
}