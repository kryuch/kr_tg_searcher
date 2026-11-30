package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;

import java.util.stream.Collectors;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class EmployeeResumeProfileProjectMapper implements TMapper<EmployeeProfileProjectEntity, EmployeeResumeProfileProjectDto> {

    @Mapping(target = "organisation", source = "organisation.name")
    @Mapping(target = "role", source = "role.name")
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeResumeProfileProjectDto fromEntity(EmployeeProfileProjectEntity entity);

    @Mapping(target = "organisation", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeProfileProjectEntity toEntity(EmployeeResumeProfileProjectDto dto);

    @Mapping(target = "organisation", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "skills", ignore = true)
    public abstract EmployeeProfileProjectEntity mergeToEntity(EmployeeResumeProfileProjectDto dto, @MappingTarget EmployeeProfileProjectEntity entity);

    @AfterMapping
    protected void afterToDto(@MappingTarget EmployeeResumeProfileProjectDto dto, EmployeeProfileProjectEntity entity) {
        dto.setSkills(entity.getSkills().stream().map(DevelopmentSkillEntity::getName).collect(Collectors.toSet()));
    }
}
