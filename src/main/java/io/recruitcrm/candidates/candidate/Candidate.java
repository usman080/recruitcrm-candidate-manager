package io.recruitcrm.candidates.candidate;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "candidates", indexes = {
        @Index(name = "idx_candidate_email", columnList = "email", unique = true),
        @Index(name = "idx_candidate_location", columnList = "location"),
        @Index(name = "idx_candidate_experience", columnList = "years_experience")
})
public class Candidate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 254, unique = true)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(length = 120)
    private String currentTitle;

    @Column(length = 120)
    private String company;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(nullable = false)
    private int yearsExperience;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "candidate_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"candidate_id", "skill"}),
            indexes = @Index(name = "idx_candidate_skill", columnList = "skill"))
    @Column(name = "skill", nullable = false, length = 60)
    private Set<String> skills = new LinkedHashSet<>();

    @Column(nullable = false, length = 40)
    private String availability;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Candidate() { }

    public Candidate(CandidateRequest request) {
        updateFrom(request);
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateFrom(CandidateRequest request) {
        this.fullName = request.fullName().trim();
        this.email = request.email().trim().toLowerCase(Locale.ROOT);
        this.phone = clean(request.phone());
        this.currentTitle = clean(request.currentTitle());
        this.company = clean(request.company());
        this.location = request.location().trim();
        this.yearsExperience = request.yearsExperience();
        this.skills = new LinkedHashSet<>(request.skills().stream()
                .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT)).toList());
        this.availability = request.availability().trim();
        this.updatedAt = Instant.now();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public UUID getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCurrentTitle() { return currentTitle; }
    public String getCompany() { return company; }
    public String getLocation() { return location; }
    public int getYearsExperience() { return yearsExperience; }
    public Set<String> getSkills() { return Set.copyOf(skills); }
    public String getAvailability() { return availability; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
