package com.epam.rd.autocode.assessment.appliances.exception;

/** Thrown when cancellation is attempted before an employee approves the order. */
public class OrderNotApprovedException extends BusinessException {

    public OrderNotApprovedException() {
        super("error.order.notApprovedForCancellation");
    }
}