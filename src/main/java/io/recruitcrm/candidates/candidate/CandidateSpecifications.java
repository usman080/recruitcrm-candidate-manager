package io.recruitcrm.candidates.candidate;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class CandidateSpecifications {
    private CandidateSpecifications() { }

    public static Specification<Candidate> matching(CandidateSearch search) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            String term = normalized(search.query());
            if (term != null) {
                String pattern = "%" + escapeLike(term) + "%";
                var skillJoin = root.<Candidate, String>join("skills", JoinType.LEFT);
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("fullName")), pattern, '\\'),
                        builder.like(builder.lower(root.get("email")), pattern, '\\'),
                        builder.like(builder.lower(root.get("company")), pattern, '\\'),
                        builder.like(builder.lower(root.get("currentTitle")), pattern, '\\'),
                        builder.like(builder.lower(root.get("location")), pattern, '\\'),
                        builder.like(builder.lower(skillJoin), pattern, '\\')));
                query.distinct(true);
            }
            addContains(predicates, builder, root.get("location"), search.location());
            addContains(predicates, builder, root.get("company"), search.company());
            if (search.skill() != null && !search.skill().isBlank()) {
                var skills = root.<Candidate, String>join("skills", JoinType.INNER);
                predicates.add(builder.equal(builder.lower(skills), search.skill().trim().toLowerCase(Locale.ROOT)));
                query.distinct(true);
            }
            if (search.minExperience() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("yearsExperience"), search.minExperience()));
            }
            if (search.maxExperience() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("yearsExperience"), search.maxExperience()));
            }
            if (search.availability() != null && !search.availability().isBlank()) {
                predicates.add(builder.equal(builder.lower(root.get("availability")),
                        search.availability().trim().toLowerCase(Locale.ROOT)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addContains(List<Predicate> predicates,
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Path<String> path, String value) {
        if (value != null && !value.isBlank()) {
            predicates.add(builder.like(builder.lower(path), "%" + escapeLike(value.trim().toLowerCase(Locale.ROOT)) + "%", '\\'));
        }
    }

    private static String normalized(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
