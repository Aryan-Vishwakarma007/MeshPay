package com.upi.mesh;

import com.upi.mesh.repository.AccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class Step5Runner implements CommandLineRunner {

    private final AccountRepository accountRepository;

    public Step5Runner(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public void run(String... args) {
        System.out.println("Repository class = " + accountRepository.getClass());
        System.out.println("count = " + accountRepository.count());

        accountRepository.findAll().forEach(a ->
                System.out.println(a.getId() + " | " + a.getUpiId() + " | "
                        + a.getHolderName() + " | " + a.getBalancePaise()));

        accountRepository.findByUpiId("alice@mesh").ifPresent(a ->
                System.out.println("Found by upiId: " + a.getHolderName()));
    }
}