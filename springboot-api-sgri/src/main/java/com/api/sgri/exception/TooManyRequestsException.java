package com.api.sgri.exception;

import java.time.Duration;

public class TooManyRequestsException extends Exception {

    private final Duration reintentarEn;

    public TooManyRequestsException(Duration reintentarEn) {
        super("Demasiados intentos");
        this.reintentarEn = reintentarEn;
    }

    public Duration getReintentarEn() {
        return reintentarEn;
    }
}
