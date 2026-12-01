package io.recruitcrm.candidates.candidate;

public record CandidateSearch(String query, String location, String company, String skill,
        Integer minExperience, Integer maxExperience, String availability, CandidateStatus status) { }
