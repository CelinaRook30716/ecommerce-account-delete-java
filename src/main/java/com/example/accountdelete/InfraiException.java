package com.example.accountdelete;

public final class InfraiException extends RuntimeException {
    private final int status;
    public InfraiException(String code, String message, int status) { super(code + ": " + message); this.status = status; }
    public int status() { return status; }
}
