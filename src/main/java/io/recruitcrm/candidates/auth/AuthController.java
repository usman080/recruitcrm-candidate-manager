package io.recruitcrm.candidates.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final CurrentActor currentActor;

    public AuthController(AuthService authService, CurrentActor currentActor) {
        this.authService = authService;
        this.currentActor = currentActor;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponses.Registered register(@Valid @RequestBody AuthRequests.Register request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponses.Tokens login(@Valid @RequestBody AuthRequests.Login request, HttpServletRequest servletRequest) {
        return authService.login(request, servletRequest.getHeader("User-Agent"), servletRequest.getRemoteAddr());
    }

    @PostMapping("/refresh")
    public AuthResponses.Tokens refresh(@Valid @RequestBody AuthRequests.Refresh request, HttpServletRequest servletRequest) {
        return authService.refresh(request, servletRequest.getHeader("User-Agent"), servletRequest.getRemoteAddr());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void logout(@Valid @RequestBody AuthRequests.Logout request) {
        authService.logout(request, currentActor.id());
    }

    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void logoutAll() { authService.logoutAll(currentActor.id()); }

    @GetMapping("/sessions")
    @SecurityRequirement(name = "bearerAuth")
    public List<AuthResponses.Session> sessions() { return authService.sessions(currentActor.id()); }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void revokeSession(@PathVariable UUID sessionId) { authService.revokeSession(currentActor.id(), sessionId); }
}
