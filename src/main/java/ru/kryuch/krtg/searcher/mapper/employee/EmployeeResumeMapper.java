package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeContactEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeLanguageEntity;
import ru.kryuch.krtg.searcher.helper.ResumeReferences;
import ru.kryuch.krtg.searcher.mapper.TMapper;
import ru.kryuch.krtg.searcher.type.ContactType;

import java.util.Collection;
import java.util.List;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    uses = {EmployeeResumeEducationMapper.class, EmployeeResumeProfileMapper.class, ResumeReferences.class}
)
public abstract class EmployeeResumeMapper implements TMapper<EmployeeEntity, EmployeeResumeDto> {

    @Override
    @Mapping(target = "citizenship", source = "citizenship.name")
    @Mapping(target = "city", source = "city.name")
    @Mapping(target = "gender", expression = "java(entity.getIsMale() == null ? null : (entity.getIsMale() ? \"Мужской\" : \"Женский\"))")
    @Mapping(target = "contacts", source = "contacts", qualifiedByName = "contactsToDto")
    @Mapping(target = "state", source = "city.state.name")
    public abstract EmployeeResumeDto fromEntity(EmployeeEntity entity);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "isMale", ignore = true)
    @Mapping(target = "citizenship", ignore = true)
    @Mapping(target = "city", ignore = true)
    @Mapping(target = "contacts", ignore = true)
    @Mapping(target = "languages", ignore = true)
    @Mapping(target = "profiles", qualifiedByName = "resumeProfiles")
    @Mapping(target = "educations", qualifiedByName = "resumeEducations")
    public abstract EmployeeEntity toEntity(EmployeeResumeDto dto);

    @Override
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "isMale", ignore = true)
    @Mapping(target = "citizenship", ignore = true)
    @Mapping(target = "city", ignore = true)
    @Mapping(target = "contacts", ignore = true)
    @Mapping(target = "languages", ignore = true)
    public abstract EmployeeEntity mergeToEntity(EmployeeResumeDto dto, @MappingTarget EmployeeEntity entity);

    // ==================== Вспомогательные методы ====================

    @Named("contactsToDto")
    protected List<EmployeeContactDto> contactsToDto(Collection<EmployeeContactEntity> contacts) {
        if (contacts == null) {
            return List.of();
        }
        return contacts.stream()
            .map(c -> new EmployeeContactDto(c.getValue(), parseContactType(c.getType())))
            .toList();
    }

    @Mapping(target = "language", source = "language.name")
    protected abstract EmployeeResumeLanguageDto languageToDto(EmployeeLanguageEntity entity);

    private ContactType parseContactType(String type) {
        if (type == null) {
            return ContactType.OTHER;
        }
        try {
            return ContactType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return ContactType.OTHER;
        }
    }


    @AfterMapping
    protected void fillGender(EmployeeResumeDto dto, @MappingTarget EmployeeEntity entity) {
        entity.setIsMale(dto.getGender() == null ? null : "Мужской".equalsIgnoreCase(dto.getGender()));
    }
}