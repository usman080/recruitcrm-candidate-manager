package io.recruitcrm.candidates.candidate;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CandidateResponse(UUID id, String fullName, String email, String phone,
        String currentTitle, String company, String location, int yearsExperience,
        CandidateStatus status, Set<String> skills, String availability, long version,
        Instant createdAt, Instant updatedAt, UUID createdBy, UUID updatedBy) {
    static CandidateResponse from(Candidate candidate) {
        return new CandidateResponse(candidate.getId(), candidate.getFullName(), candidate.getEmail(),
                candidate.getPhone(), candidate.getCurrentTitle(), candidate.getCompany(), candidate.getLocation(),
                candidate.getYearsExperience(), candidate.getStatus(), candidate.getSkills(), candidate.getAvailability(),
                candidate.getVersion(), candidate.getCreatedAt(), candidate.getUpdatedAt(),
                candidate.getCreatedBy(), candidate.getUpdatedBy());
    }
}
