package com.wsk.SEMS.Exceptions;

public class ExpenditureNotFoundException extends RuntimeException {
    public ExpenditureNotFoundException(String message) {
        super(message);
    }
}
