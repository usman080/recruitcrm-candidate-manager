package io.recruitcrm.candidates.candidate;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "candidates")
@SQLRestriction("deleted = false")
public class Candidate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(name = "current_title", length = 120)
    private String currentTitle;

    @Column(length = 120)
    private String company;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(name = "years_of_experience", nullable = false)
    private int yearsExperience;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CandidateStatus status = CandidateStatus.NEW;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "candidate_skills", joinColumns = @JoinColumn(name = "candidate_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"candidate_id", "skill"}))
    @Column(name = "skill", nullable = false, length = 60)
    private Set<String> skills = new LinkedHashSet<>();

    @Column(nullable = false, length = 40)
    private String availability;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "updated_by", nullable = false)
    private UUID updatedBy;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(nullable = false)
    private boolean deleted;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "search_text", insertable = false, updatable = false)
    private String searchText;

    protected Candidate() { }

    public Candidate(CandidateRequest request, UUID actorId) {
        updateFrom(request, actorId, true);
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        this.createdBy = actorId;
        this.updatedBy = actorId;
    }

    public void updateFrom(CandidateRequest request, UUID actorId, boolean creating) {
        this.fullName = request.fullName().trim();
        this.email = request.email().trim().toLowerCase(Locale.ROOT);
        this.phone = clean(request.phone());
        this.currentTitle = clean(request.currentTitle());
        this.company = clean(request.company());
        this.location = request.location().trim();
        this.yearsExperience = request.yearsExperience();
        this.status = request.status() == null ? (creating ? CandidateStatus.NEW : status) : request.status();
        this.skills = new LinkedHashSet<>(request.skills().stream()
                .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT)).toList());
        this.availability = request.availability().trim();
        this.updatedAt = Instant.now();
        this.updatedBy = actorId;
    }

    public void softDelete(UUID actorId) {
        this.deleted = true;
        this.deletedAt = Instant.now();
        this.updatedAt = this.deletedAt;
        this.updatedBy = actorId;
    }

    private static String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public UUID getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCurrentTitle() { return currentTitle; }
    public String getCompany() { return company; }
    public String getLocation() { return location; }
    public int getYearsExperience() { return yearsExperience; }
    public CandidateStatus getStatus() { return status; }
    public Set<String> getSkills() { return Set.copyOf(skills); }
    public String getAvailability() { return availability; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getUpdatedBy() { return updatedBy; }
    public long getVersion() { return version; }
    public boolean isDeleted() { return deleted; }
    public Instant getDeletedAt() { return deletedAt; }
    public String getSearchText() { return searchText; }
}
