package io.recruitcrm.candidates.candidate;

import java.util.UUID;

public class StaleCandidateException extends RuntimeException {
    public StaleCandidateException(UUID id) { super("Candidate was modified by another request: " + id); }
}
