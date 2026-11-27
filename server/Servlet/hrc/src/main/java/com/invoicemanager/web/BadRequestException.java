package com.invoicemanager.web;

/** Invalid client input; reported as HTTP 400 with a readable message. */
public class BadRequestException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BadRequestException(String message) {
        super(message);
    }
}
