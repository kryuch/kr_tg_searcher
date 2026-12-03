package ru.kryuch.krtg.searcher.mapper.employee;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeContactEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeLanguageEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;
import ru.kryuch.krtg.searcher.type.ContactType;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    uses = {EmployeeEducationMapper.class, EmployeeProfileMapper.class}
)
public abstract class EmployeeResumeMapper implements TMapper<EmployeeEntity, EmployeeResumeDto> {

    @Override
    @Mapping(target = "citizenship", source = "citizenship.name")
    @Mapping(target = "city", source = "city.name")
    @Mapping(target = "gender", expression = "java(entity.getIsMale() == null ? null : (entity.getIsMale() ? \"Мужской\" : \"Женский\"))")
    @Mapping(target = "contacts", source = "contacts", qualifiedByName = "contactsToDto")
    @Mapping(target = "languages", source = "languages", qualifiedByName = "languagesToDto")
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

    @Named("languagesToDto")
    protected List<EmployeeLanguageDto> languagesToDto(Collection<EmployeeLanguageEntity> languages) {
        if (languages == null) {
            return List.of();
        }
        return languages.stream()
            .map(l -> {
                EmployeeLanguageDto dto = new EmployeeLanguageDto();
                dto.setLanguageId(l.getLanguage().getId());
                dto.setLevel(l.getLevel());
                return dto;
            })
            .toList();
    }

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
        entity.setIsMale (Objects.equals(dto.getGender(), "Мужской"));
    }
}