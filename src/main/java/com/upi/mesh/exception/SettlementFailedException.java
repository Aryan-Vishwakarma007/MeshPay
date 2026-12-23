package com.upi.mesh.exception;

public class SettlementFailedException extends RuntimeException {
    public SettlementFailedException(String message, Throwable cause) {
        super(message, cause);   
    }
}
