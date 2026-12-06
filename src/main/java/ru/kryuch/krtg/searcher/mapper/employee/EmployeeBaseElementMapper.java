package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSkillRepository;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class EmployeeBaseElementMapper {

    @Autowired
    protected DevelopmentSkillRepository developmentSkillRepository;

    protected Set<Long> skillIds(Collection<DevelopmentSkillEntity> skills) {
        if (CollectionUtils.isEmpty(skills)) {
            return Set.of();
        }
        return skills.stream()
            .map(DevelopmentSkillEntity::getId)
            .collect(Collectors.toSet());
    }

    protected Set<DevelopmentSkillEntity> getSkills(Collection<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return new HashSet<>();
        }
        return new HashSet<>(developmentSkillRepository.findAllById(ids));
    }
}
