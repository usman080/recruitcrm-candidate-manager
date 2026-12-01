package io.recruitcrm.candidates.candidate;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CandidateService {
    private final CandidateRepository repository;
    private final io.recruitcrm.candidates.auth.CurrentActor currentActor;

    public CandidateService(CandidateRepository repository, io.recruitcrm.candidates.auth.CurrentActor currentActor) {
        this.repository = repository;
        this.currentActor = currentActor;
    }

    public CandidateResponse create(CandidateRequest request) {
        if (request.version() != null) throw new InvalidSearchException("version cannot be set when creating a candidate");
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException(request.email());
        }
        return CandidateResponse.from(repository.save(new Candidate(request, currentActor.id())));
    }

    @Transactional(readOnly = true)
    public Page<CandidateResponse> search(CandidateSearch search, int page, int size, String sortProperty, String direction) {
        if (search.minExperience() != null && search.maxExperience() != null
                && search.minExperience() > search.maxExperience()) {
            throw new InvalidSearchException("minExperience must be less than or equal to maxExperience");
        }
        if (!CandidateSort.ALLOWED.contains(sortProperty)) throw new InvalidSearchException("Unsupported sort property");
        Sort.Direction sortDirection;
        try { sortDirection = Sort.Direction.fromString(direction); }
        catch (IllegalArgumentException exception) { throw new InvalidSearchException("sort direction must be asc or desc"); }
        return repository.findAll(CandidateSpecifications.matching(search),
                PageRequest.of(page, size, Sort.by(new Sort.Order(sortDirection, CandidateSort.property(sortProperty)),
                        Sort.Order.asc("id"))))
                .map(CandidateResponse::from);
    }

    @Transactional(readOnly = true)
    public CandidateResponse get(UUID id) {
        return CandidateResponse.from(repository.findById(id).orElseThrow(() -> new CandidateNotFoundException(id)));
    }

    public CandidateResponse update(UUID id, CandidateRequest request) {
        if (request.version() == null) throw new InvalidSearchException("version is required when updating a candidate");
        Candidate candidate = repository.findById(id).orElseThrow(() -> new CandidateNotFoundException(id));
        if (candidate.getVersion() != request.version()) throw new StaleCandidateException(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new DuplicateEmailException(request.email());
        }
        candidate.updateFrom(request, currentActor.id(), false);
        repository.saveAndFlush(candidate);
        return CandidateResponse.from(candidate);
    }

    public void delete(UUID id) {
        Candidate candidate = repository.findById(id).orElseThrow(() -> new CandidateNotFoundException(id));
        candidate.softDelete(currentActor.id());
        repository.saveAndFlush(candidate);
    }
}
