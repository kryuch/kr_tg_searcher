package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.OrganisationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;
import ru.kryuch.krtg.searcher.repository.OrganisationRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentRoleRepository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class EmployeeProfileProjectMapper extends EmployeeBaseElementMapper implements TMapper<EmployeeProfileProjectEntity, EmployeeProfileProjectDto> {

    @Autowired
    protected OrganisationRepository organisationRepository;
    @Autowired
    protected DevelopmentRoleRepository developmentRoleRepository;

    @Mapping(target = "skillIds", expression = "java(skillIds(entity.getSkills()))")
    @Mapping(target = "organisationId", source = "organisation.id")
    @Mapping(target = "roleId", source = "role.id")
    public abstract EmployeeProfileProjectDto fromEntity(EmployeeProfileProjectEntity entity);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "profile", ignore = true)
    @Mapping(target = "role", ignore = true)            // выставляется в afterToEntity
    @Mapping(target = "organisation", expression = "java(getOrg(dto))")
    @Mapping(target = "skills", expression = "java(getSkills(dto.getSkillIds()))")
    public abstract EmployeeProfileProjectEntity toEntity(EmployeeProfileProjectDto dto);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "profile", ignore = true)
    @Mapping(target = "role", ignore = true)            // выставляется в afterToEntity
    @Mapping(target = "organisation", expression = "java(getOrg(dto))")
    @Mapping(target = "skills", expression = "java(getSkills(dto.getSkillIds()))")
    public abstract EmployeeProfileProjectEntity mergeToEntity(
        EmployeeProfileProjectDto dto, @MappingTarget EmployeeProfileProjectEntity entity);

    @AfterMapping
    public void afterFromEntityList(@MappingTarget List<EmployeeProfileProjectDto> dtos,
                                    Collection<EmployeeProfileProjectEntity> entities) {
        if (dtos == null || dtos.size() < 2) {
            return;
        }
        dtos.sort(Comparator.comparing(
            EmployeeProfileProjectDto::getEndAt,
            Comparator.nullsLast(Comparator.reverseOrder())
        ));
    }

    @AfterMapping
    protected void afterToEntity(@MappingTarget EmployeeProfileProjectEntity entity, EmployeeProfileProjectDto dto) {
        Long roleId = dto.getRoleId();
        entity.setRole(
            roleId == null ? null : developmentRoleRepository.findById(roleId).orElseThrow()
        );
    }

    @Named("organisationIds")
    protected Set<Long> organisationIds(Collection<OrganisationEntity> organisations) {
        if (CollectionUtils.isEmpty(organisations)) {
            return Set.of();
        }
        return organisations.stream()
            .map(OrganisationEntity::getId)
            .collect(Collectors.toSet());
    }

    protected OrganisationEntity getOrg(EmployeeProfileProjectDto dto) {
        Long organisationId = dto.getOrganisationId();
        return organisationId == null ? null : organisationRepository.findById(organisationId).orElseThrow();
    }

}
