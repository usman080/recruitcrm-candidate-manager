package io.recruitcrm.candidates.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() { }
    public record Register(@NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) { }
    public record Login(@NotBlank @Email String email, @NotBlank String password) { }
    public record Refresh(@NotBlank String refreshToken) { }
    public record Logout(@NotBlank String refreshToken) { }
}
