package ru.kryuch.krtg.searcher.helper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.dto.EmployeeDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeContactEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeLanguageEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.mapper.EmployeeMapper;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeEducationMapper;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeProfileMapper;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeProfileProjectMapper;
import ru.kryuch.krtg.searcher.repository.EmployeeRepository;
import ru.kryuch.krtg.searcher.repository.location.LocationCityRepository;
import ru.kryuch.krtg.searcher.repository.location.LocationLanguageRepository;
import ru.kryuch.krtg.searcher.repository.location.LocationStateRepository;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.springframework.util.StringUtils.hasText;

@Component
@RequiredArgsConstructor
public class EmployeeHelper {

    private final ResumeReferences resumeReferences;
    private final EmployeeMapper employeeMapper;
    private final EmployeeProfileMapper profileMapper;
    private final EmployeeProfileProjectMapper projectMapper;
    private final EmployeeEducationMapper educationMapper;
    private final LocationStateRepository locationStateRepository;
    private final LocationCityRepository locationCityRepository;
    private final LocationLanguageRepository locationLanguageRepository;
    private final EmployeeRepository employeeRepository;

    /**
     * Собирает сущность из DTO: новую (id == null) или обновлённую существующую.
     * Вызывать нужно в той же транзакции, в которой потом сохраняется сущность:
     * коллекции существующего сотрудника изменяются на месте и читаются лениво.
     *
     * Правила для всех дочерних коллекций (контакты, языки, профили, проекты, образования):
     * null в DTO означает «не менять», пустой список — «удалить все».
     */
    public EmployeeEntity dtoToEntity(EmployeeDto dto) {
        EmployeeEntity entity =
            (dto.getId() == null)
                ? employeeMapper.toEntity(dto)
                : employeeMapper.mergeToEntity(dto, employeeRepository.findById(dto.getId()).orElseThrow());

        if (dto.getCitizenshipId() != null) {
            entity.setCitizenship(locationStateRepository.findById(dto.getCitizenshipId()).orElseThrow());
        }
        if (dto.getCityId() != null) {
            entity.setCity(locationCityRepository.findById(dto.getCityId()).orElseThrow());
        }

        syncContacts(entity, dto.getContacts());
        syncLanguages(entity, dto.getLanguages());
        syncProfiles(entity, dto.getProfiles());
        syncEducations(entity, dto.getEducations());

        return entity;
    }

    public EmployeeEntity dtoToEntity(EmployeeResumeDto dto) {
        if (!hasText(dto.getLastName()) || !hasText(dto.getFirstName()) || dto.getBirthDate() == null) {
            throw new BusinessException("Укажите в резюме фамилию, имя и дату рождения");
        }
        EmployeeEntity entity = employeeResumeMapper.toEntity(dto);
        if (entity.getMiddleName() == null) {
            entity.setMiddleName("");
        }
        if (hasText(dto.getCitizenship())) {
            entity.setCitizenship(locationStateRepository.findByNameIgnoreCase(dto.getCitizenship().strip())
                .orElseThrow(() -> new BusinessException("Страна гражданства не найдена в справочнике")));
        }
        if (hasText(dto.getCity())) {
            String city = dto.getCity().strip();
            entity.setCity((!hasText(dto.getState()) ? locationCityRepository.findByNameIgnoreCase(city)
                : locationCityRepository.findByNameIgnoreCaseAndStateNameIgnoreCase(city, dto.getState().strip()))
                .orElseThrow(() -> new BusinessException("Город не найден в справочнике")));
        }

        syncContacts(entity, dto.getContacts());
        if (dto.getLanguages() != null) {
            syncLanguages(entity, dto.getLanguages().stream().map(language -> {
                if (language == null || !hasText(language.getLanguage())) {
                    throw new BusinessException("Укажите название языка в резюме");
                }
                EmployeeLanguageDto resolved = new EmployeeLanguageDto();
                resolved.setLanguageId(resumeReferences.language(language.getLanguage()).getId());
                resolved.setLevel(language.getLevel());
                return resolved;
            }).toList());
        }
        linkProfiles(entity);
        linkEducations(entity);

        return entity;
    }

    /**
     * Приводит контакты к списку из DTO, не заменяя саму коллекцию:
     * совпавшие (тип + значение) остаются как есть, лишние удаляются, новые добавляются.
     */
    private void syncContacts(EmployeeEntity entity, List<EmployeeContactDto> dtos) {
        if (dtos == null) {
            return;
        }
        Set<EmployeeContactEntity> current = entity.getContacts();
        if (current == null) {
            current = new HashSet<>();
            entity.setContacts(current);
        }

        Set<ContactKey> wanted = dtos.stream()
            .map(c -> new ContactKey(c.getType().name(), c.getValue()))
            .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<ContactKey> present = new HashSet<>();
        for (Iterator<EmployeeContactEntity> it = current.iterator(); it.hasNext(); ) {
            EmployeeContactEntity contact = it.next();
            ContactKey key = new ContactKey(contact.getType(), contact.getValue());
            if (!wanted.contains(key) || !present.add(key)) {
                it.remove(); // orphanRemoval удалит строку
            }
        }

        for (ContactKey key : wanted) {
            if (!present.contains(key)) {
                EmployeeContactEntity contact = new EmployeeContactEntity();
                contact.setEmployee(entity);
                contact.setType(key.type());
                contact.setValue(key.value());
                current.add(contact);
            }
        }
    }

    /**
     * Приводит языки к списку из DTO. Ключ — id языка: у существующей записи обновляется
     * только уровень. Пересоздавать запись нельзя: Hibernate выполняет вставки раньше удалений,
     * и уникальный ключ (employee_id, language_id) был бы нарушен.
     * Дубликаты языка в DTO схлопываются, побеждает последний.
     */
    private void syncLanguages(EmployeeEntity entity, List<EmployeeLanguageDto> dtos) {
        if (dtos == null) {
            return;
        }
        Set<EmployeeLanguageEntity> current = entity.getLanguages();
        if (current == null) {
            current = new HashSet<>();
            entity.setLanguages(current);
        }

        Map<Long, String> wanted = new LinkedHashMap<>();
        for (EmployeeLanguageDto l : dtos) {
            wanted.put(l.getLanguageId(), l.getLevel());
        }

        Map<Long, EmployeeLanguageEntity> present = new HashMap<>();
        for (Iterator<EmployeeLanguageEntity> it = current.iterator(); it.hasNext(); ) {
            EmployeeLanguageEntity lang = it.next();
            Long languageId = lang.getLanguage().getId();
            if (!wanted.containsKey(languageId) || present.containsKey(languageId)) {
                it.remove(); // orphanRemoval удалит строку
            } else {
                present.put(languageId, lang);
            }
        }

        for (Map.Entry<Long, String> e : wanted.entrySet()) {
            EmployeeLanguageEntity lang = present.get(e.getKey());
            if (lang == null) {
                lang = new EmployeeLanguageEntity();
                lang.setEmployee(entity);
                lang.setLanguage(locationLanguageRepository.findById(e.getKey()).orElseThrow());
                current.add(lang);
            }
            lang.setLevel(e.getValue());
        }
    }

    // ==================== Профили, проекты, образования ====================

    private void syncProfiles(EmployeeEntity entity, List<EmployeeProfileDto> dtos) {
        if (dtos == null) {
            return;
        }
        if (entity.getProfiles() == null) {
            entity.setProfiles(new HashSet<>());
        }
        syncById(
            entity.getProfiles(),
            dtos,
            EmployeeProfileDto::getId,
            EmployeeProfileEntity::getId,
            (d, profile) -> {
                profileMapper.mergeToEntity(d, profile);
                syncProjects(profile, d.getProjects());
            },
            d -> {
                EmployeeProfileEntity profile = profileMapper.toEntity(d);
                profile.setEmployee(entity);
                syncProjects(profile, d.getProjects());
                return profile;
            },
            "Профиль"
        );
    }

    private void syncProjects(EmployeeProfileEntity profile, List<EmployeeProfileProjectDto> dtos) {
        if (dtos == null) {
            return;
        }
        if (profile.getProjects() == null) {
            profile.setProjects(new HashSet<>());
        }
        syncById(
            profile.getProjects(),
            dtos,
            EmployeeProfileProjectDto::getId,
            EmployeeProfileProjectEntity::getId,
            (d, project) -> projectMapper.mergeToEntity(d, project),
            d -> {
                EmployeeProfileProjectEntity project = projectMapper.toEntity(d);
                project.setProfile(profile);
                return project;
            },
            "Проект"
        );
    }

    private void syncEducations(EmployeeEntity entity, List<EmployeeEducationDto> dtos) {
        if (dtos == null) {
            return;
        }
        if (entity.getEducations() == null) {
            entity.setEducations(new HashSet<>());
        }
        syncById(
            entity.getEducations(),
            dtos,
            EmployeeEducationDto::getId,
            EmployeeEducationEntity::getId,
            (d, education) -> educationMapper.mergeToEntity(d, education),
            d -> {
                EmployeeEducationEntity education = educationMapper.toEntity(d);
                education.setEmployee(entity);
                return education;
            },
            "Образование"
        );
    }

    /**
     * Синхронизация дочерних сущностей по id, без замены самой коллекции:
     * элемент с id обновляется (id должен принадлежать этой коллекции, иначе ошибка),
     * элемент без id создаётся, отсутствующие в DTO удаляются (orphanRemoval).
     */
    private <E, D> void syncById(
        Set<E> current,
        List<D> dtos,
        Function<D, Long> dtoId,
        Function<E, Long> entityId,
        BiConsumer<D, E> update,
        Function<D, E> create,
        String what
    ) {
        Map<Long, E> existing = new HashMap<>();
        for (E e : current) {
            Long id = entityId.apply(e);
            if (id != null) {
                existing.put(id, e);
            }
        }

        Set<Long> keep = new HashSet<>();
        for (D d : dtos) {
            Long id = dtoId.apply(d);
            if (id != null) {
                if (!existing.containsKey(id)) {
                    throw new NoSuchElementException(what + " id=" + id + " не найден у этого сотрудника");
                }
                keep.add(id);
            }
        }

        current.removeIf(e -> !keep.contains(entityId.apply(e)));

        for (D d : dtos) {
            Long id = dtoId.apply(d);
            if (id != null) {
                update.accept(d, existing.get(id));
            } else {
                current.add(create.apply(d));
            }
        }
    }

    private record ContactKey(String type, String value) {
    }
}
