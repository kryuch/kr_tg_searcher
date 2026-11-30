package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;


@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class EmployeeResumeEducationMapper implements TMapper<EmployeeEducationEntity, EmployeeResumeEducationDto> {

    @Mapping(target = "university", source = "university.name")
    @Mapping(target = "educationType", source = "educationType.name")
    @Mapping(target = "degree", source = "degree.name")
    @Mapping(target = "speciality", source = "speciality.name")
    public abstract EmployeeResumeEducationDto fromEntity(EmployeeEducationEntity entity);

    @Mapping(target = "university", ignore = true)
    @Mapping(target = "educationType", ignore = true)
    @Mapping(target = "degree", ignore = true)
    @Mapping(target = "speciality", ignore = true)
    public abstract EmployeeEducationEntity toEntity(EmployeeResumeEducationDto dto);

    @Mapping(target = "university", ignore = true)
    @Mapping(target = "educationType", ignore = true)
    @Mapping(target = "degree", ignore = true)
    @Mapping(target = "speciality", ignore = true)
    public abstract EmployeeEducationEntity mergeToEntity(EmployeeResumeEducationDto dto, @MappingTarget EmployeeEducationEntity entity);

}
