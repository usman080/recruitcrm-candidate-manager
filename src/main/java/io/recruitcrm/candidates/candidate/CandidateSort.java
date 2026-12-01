package io.recruitcrm.candidates.candidate;

import java.util.Map;
import java.util.Set;

public final class CandidateSort {
    private static final Map<String, String> PROPERTIES = Map.of(
            "fullName", "fullName", "createdAt", "createdAt", "updatedAt", "updatedAt",
            "yearsExperience", "yearsExperience", "location", "location", "status", "status");
    public static final Set<String> ALLOWED = PROPERTIES.keySet();
    private CandidateSort() { }
    public static String property(String apiName) { return PROPERTIES.get(apiName); }
}
