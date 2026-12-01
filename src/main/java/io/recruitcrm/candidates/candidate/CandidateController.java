package io.recruitcrm.candidates.candidate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/v1/candidates")
@Validated
@SecurityRequirement(name = "bearerAuth")
public class CandidateController {
    private final CandidateService service;

    public CandidateController(CandidateService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CANDIDATE_WRITE')")
    public CandidateResponse create(@Valid @RequestBody CandidateRequest request) { return service.create(request); }

    @GetMapping
    @PreAuthorize("hasAuthority('CANDIDATE_READ')")
    public Page<CandidateResponse> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) @Min(0) Integer minExperience,
            @RequestParam(required = false) @Min(0) Integer maxExperience,
            @RequestParam(required = false) String availability,
            @RequestParam(required = false) CandidateStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "fullName") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return service.search(new CandidateSearch(query, location, company, skill,
                minExperience, maxExperience, availability, status), page, size, sort, direction);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CANDIDATE_READ')")
    public CandidateResponse get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CANDIDATE_WRITE')")
    public CandidateResponse update(@PathVariable UUID id, @Valid @RequestBody CandidateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CANDIDATE_DELETE')")
    public void delete(@PathVariable UUID id) { service.delete(id); }
}
