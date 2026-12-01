package io.recruitcrm.candidates.auth;

public class InvalidAuthRequestException extends RuntimeException {
    public InvalidAuthRequestException(String message) { super(message); }
}
