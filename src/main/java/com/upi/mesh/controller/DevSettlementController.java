package com.upi.mesh.controller;


import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.upi.mesh.service.SettlementCommand;
import com.upi.mesh.service.SettlementResult;
import com.upi.mesh.service.SettlementService;

@Profile("dev")          // sirf dev profile mein chalega
@RestController          // ye class HTTP requests leti hai
public class DevSettlementController {

    private final SettlementService service;

    // Spring service khud yahan pass karta hai
    public DevSettlementController(SettlementService service) {
        this.service = service;
    }

    @PostMapping("/api/dev/settle")     // Postman ka URL
    public SettlementResult settle(@RequestBody SettlementCommand cmd) {  // JSON → object
        return service.settle(cmd);     // result → JSON
    }
}
