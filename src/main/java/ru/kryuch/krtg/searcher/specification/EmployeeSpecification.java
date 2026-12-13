package ru.kryuch.krtg.searcher.specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeFilterForVacancyDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentGradeEntity;

import java.util.ArrayList;
import java.util.List;

public final class EmployeeSpecification {

    private EmployeeSpecification() {
    }

    public static Specification<EmployeeEntity> byFilter(EmployeeFilterForVacancyDto filter) {
        return (root, query, cb) -> {
            if (filter == null) {
                return cb.conjunction();
            }

            boolean hasGradeFilter = filter.getGradeCodes() != null && !filter.getGradeCodes().isEmpty();
            boolean hasWorkFormatFilter = filter.getWorkFormat() != null;
            boolean hasTitleFilter = filter.getTitle() != null && !filter.getTitle().isBlank();
            boolean hasFulltimeFilter = filter.isFulltime();

            // Only join profiles if at least one profile-level filter is active
            if (!hasGradeFilter && !hasWorkFormatFilter && !hasTitleFilter && !hasFulltimeFilter) {
                return cb.conjunction();
            }

            // Prevent duplicate EmployeeEntity rows when an employee has multiple matching profiles
            if (query != null) {
                query.distinct(true);
            }

            Join<EmployeeEntity, EmployeeProfileEntity> profileJoin = root.join("profiles", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();

            if (hasGradeFilter) {
                Join<EmployeeProfileEntity, DevelopmentGradeEntity> gradeJoin = profileJoin.join("grades", JoinType.INNER);
                predicates.add(gradeJoin.get("code").in(filter.getGradeCodes()));
            }

            // if (hasWorkFormatFilter) {
            //     predicates.add(cb.equal(profileJoin.get("workFormat"), filter.getWorkFormat()));
            // }

            if (hasTitleFilter) {
                String pattern = "%" + filter.getTitle().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(profileJoin.get("name")), pattern));
            }

            // if (hasFulltimeFilter) {
            //     predicates.add(cb.isTrue(profileJoin.get("isFulltime")));
            // }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
