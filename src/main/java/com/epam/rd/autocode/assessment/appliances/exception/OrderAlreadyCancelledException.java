package com.epam.rd.autocode.assessment.appliances.exception;

/** Thrown when an already-cancelled order is cancelled again. */
public class OrderAlreadyCancelledException extends BusinessException {

    public OrderAlreadyCancelledException() {
        super("error.order.alreadyCancelled");
    }
}