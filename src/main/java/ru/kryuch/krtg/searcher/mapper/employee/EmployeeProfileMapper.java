package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeProfileDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentGradeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentGradeRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSpecializationRepository;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    uses = {EmployeeProfileProjectMapper.class}
)
public abstract class EmployeeProfileMapper extends EmployeeBaseElementMapper implements TMapper<EmployeeProfileEntity, EmployeeProfileDto> {

    @Autowired
    protected DevelopmentGradeRepository developmentGradeRepository;
    @Autowired
    protected DevelopmentSpecializationRepository developmentSpecializationRepository;

    @Override
    @Mapping(target = "skillIds", expression = "java(skillIds(entity.getSkills()))")
    @Mapping(target = "gradeIds", source = "grades", qualifiedByName = "gradeIds")
    @Mapping(target = "developmentSpecializationId", source = "developmentSpecialization.id")
    public abstract EmployeeProfileDto fromEntity(EmployeeProfileEntity entity);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "employee", ignore = true)
    @Mapping(target = "projects", ignore = true)        // синхронизируются в EmployeeHelper
    @Mapping(target = "skills", expression = "java(getSkills(dto.getSkillIds()))")
    @Mapping(target = "grades", expression = "java(getGrades(dto))")
    public abstract EmployeeProfileEntity toEntity(EmployeeProfileDto dto);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "employee", ignore = true)
    @Mapping(target = "projects", ignore = true)        // синхронизируются в EmployeeHelper
    @Mapping(target = "skills", expression = "java(getSkills(dto.getSkillIds()))")
    @Mapping(target = "grades", expression = "java(getGrades(dto))")
    public abstract EmployeeProfileEntity mergeToEntity(EmployeeProfileDto dto, @MappingTarget EmployeeProfileEntity entity);

    @Named("gradeIds")
    protected Set<Long> gradeIds(Collection<DevelopmentGradeEntity> grades) {
        if (grades == null) {
            return Set.of();
        }
        return grades.stream()
            .map(DevelopmentGradeEntity::getId)
            .collect(Collectors.toSet());
    }

    protected Set<DevelopmentGradeEntity> getGrades(EmployeeProfileDto dto) {
        if (CollectionUtils.isEmpty(dto.getGradeIds())) {
            return new HashSet<>();
        }
        return new HashSet<>(developmentGradeRepository.findAllById(dto.getGradeIds()));
    }

    @AfterMapping
    protected void afterToEntity(@MappingTarget EmployeeProfileEntity entity, EmployeeProfileDto dto) {
        Long specializationId = dto.getDevelopmentSpecializationId();
        entity.setDevelopmentSpecialization(
            specializationId == null
                ? null
                : developmentSpecializationRepository.findById(specializationId).orElseThrow()
        );
    }
}
