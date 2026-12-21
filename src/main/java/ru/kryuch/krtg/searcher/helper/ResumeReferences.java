package ru.kryuch.krtg.searcher.helper;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.OrganisationEntity;
import ru.kryuch.krtg.searcher.entity.development.*;
import ru.kryuch.krtg.searcher.entity.education.*;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationLanguageEntity;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeResumeEducationMapper;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeResumeProfileProjectMapper;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.springframework.util.StringUtils.hasText;

@Component
@RequiredArgsConstructor
public class ResumeReferences {
    private final EntityManager em;
    private final EmployeeResumeEducationMapper educationMapper;
    private final EmployeeResumeProfileProjectMapper projectMapper;

    @Named("resumeEducations")
    public Set<EmployeeEducationEntity> educations(List<EmployeeResumeEducationDto> items) {
        return mapSet(items, dto -> {
            if (!hasText(dto.getUniversity()) || !hasText(dto.getSpeciality())
                || !hasText(dto.getDegree()) || !hasText(dto.getEducationType())) {
                throw new BusinessException("Укажите вуз, специальность, степень и тип образования");
            }
            EmployeeEducationEntity education = educationMapper.toEntity(dto);
            education.setUniversity(resolve(EducationUniversityEntity.class, dto.getUniversity(),
                name -> new EducationUniversityEntity(null, code(), name)));
            education.setSpeciality(resolve(EducationSpecialtyEntity.class, dto.getSpeciality(),
                name -> new EducationSpecialtyEntity(null, code(), name)));
            education.setDegree(resolve(EducationDegreeEntity.class, dto.getDegree(),
                name -> new EducationDegreeEntity(null, code(), name)));
            education.setEducationType(resolve(EducationTypeEntity.class, dto.getEducationType(),
                name -> new EducationTypeEntity(null, code(), name)));
            return education;
        });
    }

    @Named("resumeProfiles")
    public Set<EmployeeProfileEntity> profiles(List<EmployeeResumeProfileDto> items) {
        return mapSet(items, dto -> {
            if (!hasText(dto.getName())) {
                throw new BusinessException("Укажите название профиля");
            }
            EmployeeProfileEntity profile = new EmployeeProfileEntity();
            profile.setName(dto.getName());
            profile.setRatePerHour(dto.getRatePerHour());
            profile.setDevelopmentSpecialization(resolve(DevelopmentSpecializationEntity.class,
                dto.getDevelopmentSpecialization(), name -> new DevelopmentSpecializationEntity(null, code(), name)));
            profile.setGrades(mapSet(dto.getGrades(), this::grade));
            profile.setSkills(skills(dto.getSkills()));
            profile.setProjects(mapSet(dto.getProjects(), this::project));
            return profile;
        });
    }

    private EmployeeProfileProjectEntity project(EmployeeResumeProfileProjectDto dto) {
        if (!hasText(dto.getName())) {
            throw new BusinessException("Укажите название проекта");
        }
        EmployeeProfileProjectEntity project = projectMapper.toEntity(dto);
        project.setSkills(skills(dto.getSkills()));
        project.setRole(resolve(DevelopmentRoleEntity.class, dto.getRole(),
            name -> new DevelopmentRoleEntity(null, code(), name)));
        project.setOrganisation(resolve(OrganisationEntity.class, dto.getOrganisation(), name -> {
            OrganisationEntity organisation = new OrganisationEntity();
            organisation.setName(name);
            return organisation;
        }));
        return project;
    }

    private Set<DevelopmentSkillEntity> skills(Set<String> names) {
        return mapSet(names, value -> resolve(DevelopmentSkillEntity.class, value,
            name -> new DevelopmentSkillEntity(null, code(), name)));
    }

    private DevelopmentGradeEntity grade(String value) {
        return resolve(DevelopmentGradeEntity.class, value, name -> {
            DevelopmentGradeEntity grade = new DevelopmentGradeEntity();
            grade.setName(name);
            grade.setCode(code());
            return grade;
        });
    }

    LocationLanguageEntity language(String value) {
        return resolve(LocationLanguageEntity.class, value, name -> {
            LocationLanguageEntity language = new LocationLanguageEntity();
            language.setName(name);
            language.setCode(code());
            return language;
        });
    }

    private <T> T resolve(Class<T> type, String value, Function<String, T> create) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String name = value.strip();
        String query = "from " + type.getSimpleName() + " where lower(name) = lower(:name) order by id";
        List<T> matches = em.createQuery(query, type).setParameter("name", name).setMaxResults(1).getResultList();
        if (!matches.isEmpty()) {
            return matches.get(0);
        }
        T item = create.apply(name);
        em.persist(item);
        return item;
    }

    private static String code() {
        // Самое короткое поле code в справочниках вмещает 8 символов.
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static <T, R> Set<R> mapSet(Collection<T> items, Function<T, R> convert) {
        Set<R> result = new LinkedHashSet<>();
        if (items != null) {
            items.stream().filter(Objects::nonNull).map(convert).filter(Objects::nonNull).forEach(result::add);
        }
        return result;
    }
}
