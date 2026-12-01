package io.recruitcrm.candidates.auth;

public class DuplicateAccountException extends RuntimeException {
    public DuplicateAccountException() { super("An account with that email already exists"); }
}
