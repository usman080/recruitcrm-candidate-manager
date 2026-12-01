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

    public CandidateService(CandidateRepository repository) { this.repository = repository; }

    public CandidateResponse create(CandidateRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException(request.email());
        }
        return CandidateResponse.from(repository.save(new Candidate(request)));
    }

    @Transactional(readOnly = true)
    public Page<CandidateResponse> search(CandidateSearch search, int page, int size) {
        if (search.minExperience() != null && search.maxExperience() != null
                && search.minExperience() > search.maxExperience()) {
            throw new InvalidSearchException("minExperience must be less than or equal to maxExperience");
        }
        return repository.findAll(CandidateSpecifications.matching(search),
                PageRequest.of(page, size, Sort.by(Sort.Order.asc("fullName"), Sort.Order.asc("id"))))
                .map(CandidateResponse::from);
    }

    @Transactional(readOnly = true)
    public CandidateResponse get(UUID id) {
        return CandidateResponse.from(repository.findById(id).orElseThrow(() -> new CandidateNotFoundException(id)));
    }

    public CandidateResponse update(UUID id, CandidateRequest request) {
        Candidate candidate = repository.findById(id).orElseThrow(() -> new CandidateNotFoundException(id));
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new DuplicateEmailException(request.email());
        }
        candidate.updateFrom(request);
        return CandidateResponse.from(repository.save(candidate));
    }

    public void delete(UUID id) {
        if (!repository.existsById(id)) throw new CandidateNotFoundException(id);
        repository.deleteById(id);
    }
}
