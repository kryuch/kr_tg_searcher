package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentGradeEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;

import java.util.stream.Collectors;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class EmployeeResumeProfileMapper implements TMapper <EmployeeProfileEntity, EmployeeResumeProfileDto> {

    @Mapping(target = "developmentSpecialization", source = "developmentSpecialization.name")
    @Mapping(target = "grades", ignore = true)
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeResumeProfileDto fromEntity(EmployeeProfileEntity entity);

    @Mapping(target = "developmentSpecialization", ignore = true)
    @Mapping(target = "grades", ignore = true)
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeProfileEntity toEntity(EmployeeResumeProfileDto dto);

    @Mapping(target = "developmentSpecialization", ignore = true)
    @Mapping(target = "grades", ignore = true)
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeProfileEntity mergeToEntity(EmployeeResumeProfileDto dto, @MappingTarget EmployeeProfileEntity entity);

    @AfterMapping
    protected void afterToDto(@MappingTarget EmployeeResumeProfileDto dto, EmployeeProfileEntity entity) {
        dto.setSkills(entity.getSkills().stream().map(DevelopmentSkillEntity::getName).collect(Collectors.toSet()));
        dto.setGrades(entity.getGrades().stream().map(DevelopmentGradeEntity::getName).collect(Collectors.toSet()));
    }
}
