package com.wsk.SEMS.Exceptions;

import com.wsk.SEMS.Model.Expenditure;

public class ExceedsBudgetException extends Exception {
    public ExceedsBudgetException(String message) {
        super(message);
    }
}
