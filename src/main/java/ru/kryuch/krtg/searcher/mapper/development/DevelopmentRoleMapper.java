package ru.kryuch.krtg.searcher.mapper.development;

import org.mapstruct.Mapper;

import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.developement.DevelopmentRoleDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public abstract class DevelopmentRoleMapper implements TMapper<DevelopmentRoleEntity, DevelopmentRoleDto> {

}
