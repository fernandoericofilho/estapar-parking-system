package com.estapar.parking.exception;

public class GarageFullException extends RuntimeException {
    public GarageFullException(String message) {
        super(message);
    }
}
