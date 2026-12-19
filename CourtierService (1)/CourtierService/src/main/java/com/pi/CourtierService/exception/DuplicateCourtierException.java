package com.pi.CourtierService.exception;

public class DuplicateCourtierException extends RuntimeException {
    public DuplicateCourtierException(String cin) {
        super("Un courtier existe déjà avec le CIN : " + cin);
    }
}
