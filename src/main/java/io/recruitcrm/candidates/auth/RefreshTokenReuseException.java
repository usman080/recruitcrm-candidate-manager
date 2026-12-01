package io.recruitcrm.candidates.auth;

public class RefreshTokenReuseException extends RuntimeException {
    public RefreshTokenReuseException() { super("Refresh token reuse detected; the session family was revoked"); }
}
