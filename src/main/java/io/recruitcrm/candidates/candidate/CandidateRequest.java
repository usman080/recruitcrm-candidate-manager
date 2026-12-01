package io.recruitcrm.candidates.candidate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record CandidateRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 40) String phone,
        @Size(max = 120) String currentTitle,
        @Size(max = 120) String company,
        @NotBlank @Size(max = 120) String location,
        @NotNull @PositiveOrZero Integer yearsExperience,
        @NotNull @Size(max = 30) Set<@NotBlank @Size(max = 60) String> skills,
        @NotBlank @Size(max = 40) String availability,
        CandidateStatus status,
        @PositiveOrZero Long version
) {
    public CandidateRequest {
        if (yearsExperience != null && yearsExperience < 0) {
            throw new IllegalArgumentException("yearsExperience must be zero or greater");
        }
    }
}
