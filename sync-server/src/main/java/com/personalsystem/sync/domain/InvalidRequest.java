package com.personalsystem.sync.domain;

/** A request that breaks the contract. Shown to the device as a 400 problem. */
public class InvalidRequest extends RuntimeException {
    public InvalidRequest(String detail) {
        super(detail);
    }
}