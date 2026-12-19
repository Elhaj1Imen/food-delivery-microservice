package com.pi.CourtierService.exception;

public class CourtierNotFoundException extends RuntimeException {
    public CourtierNotFoundException(String cin) {
        super("Courtier introuvable : " + cin);
    }
}
