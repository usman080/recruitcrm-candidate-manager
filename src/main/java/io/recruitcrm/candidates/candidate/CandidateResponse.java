package io.recruitcrm.candidates.candidate;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CandidateResponse(UUID id, String fullName, String email, String phone,
        String currentTitle, String company, String location, int yearsExperience,
        Set<String> skills, String availability, Instant createdAt, Instant updatedAt) {
    static CandidateResponse from(Candidate candidate) {
        return new CandidateResponse(candidate.getId(), candidate.getFullName(), candidate.getEmail(),
                candidate.getPhone(), candidate.getCurrentTitle(), candidate.getCompany(), candidate.getLocation(),
                candidate.getYearsExperience(), candidate.getSkills(), candidate.getAvailability(),
                candidate.getCreatedAt(), candidate.getUpdatedAt());
    }
}
