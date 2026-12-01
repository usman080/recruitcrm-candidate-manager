package io.recruitcrm.candidates.auth;

import java.util.Set;

public enum UserRole {
    HIRING_MANAGER(Set.of("CANDIDATE_READ")),
    RECRUITER(Set.of("CANDIDATE_READ", "CANDIDATE_WRITE")),
    ADMIN(Set.of("CANDIDATE_READ", "CANDIDATE_WRITE", "CANDIDATE_DELETE", "USER_MANAGE"));

    private final Set<String> permissions;
    UserRole(Set<String> permissions) { this.permissions = permissions; }
    public Set<String> permissions() { return permissions; }
}
