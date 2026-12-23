package com.upi.mesh.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration                            // is class mein bean banane ke methods hain
public class ClockConfig {

    @Bean                                 // return hua object Spring manage karega
    public Clock clock() {
        return Clock.systemUTC();         // asli time, UTC mein
    }
}
