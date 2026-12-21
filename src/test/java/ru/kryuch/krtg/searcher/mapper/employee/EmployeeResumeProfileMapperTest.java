package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentGradeEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSpecializationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeResumeProfileMapperTest {

    private static final String SPECIALIZATION_NAME = "Backend";
    private static final String SKILL_JAVA = "Java";
    private static final String SKILL_SPRING = "Spring";
    private static final String GRADE_SENIOR = "Senior";
    private static final String GRADE_LEAD = "Lead";
    private static final Long PROJECT_ID = 500L;
    private static final String PROJECT_NAME = "Разработка портала";

    private EmployeeResumeProfileMapper mapper;

    private DevelopmentSpecializationEntity specialization;
    private DevelopmentSkillEntity skillJava;
    private DevelopmentSkillEntity skillSpring;
    private DevelopmentGradeEntity gradeSenior;
    private DevelopmentGradeEntity gradeLead;

    private EmployeeProfileEntity entity;
    private EmployeeResumeProfileDto dto;

    @BeforeEach
    void setUp() {
        specialization = new DevelopmentSpecializationEntity();
        specialization.setId(300L);
        specialization.setName(SPECIALIZATION_NAME);

        skillJava = new DevelopmentSkillEntity();
        skillJava.setId(1L);
        skillJava.setName(SKILL_JAVA);

        skillSpring = new DevelopmentSkillEntity();
        skillSpring.setId(2L);
        skillSpring.setName(SKILL_SPRING);

        gradeSenior = new DevelopmentGradeEntity();
        gradeSenior.setId(10L);
        gradeSenior.setName(GRADE_SENIOR);

        gradeLead = new DevelopmentGradeEntity();
        gradeLead.setId(11L);
        gradeLead.setName(GRADE_LEAD);

        mapper = Mappers.getMapper(EmployeeResumeProfileMapper.class);
        ReflectionTestUtils.setField(mapper, "employeeResumeProfileProjectMapper",
            Mappers.getMapper(EmployeeResumeProfileProjectMapper.class));

        entity = createFullEntity();
        dto = createFullDto();
    }

    // =====================================================================
    // fromEntity
    // =====================================================================

    @Nested
    class FromEntity {

        @Test
        void shouldMapAllFields() {
            EmployeeResumeProfileDto result = mapper.fromEntity(entity);

            assertThat(result.getName()).isEqualTo("Java Developer");
            assertThat(result.getDevelopmentSpecialization()).isEqualTo(SPECIALIZATION_NAME);
            assertThat(result.getSkills()).containsExactlyInAnyOrder(SKILL_JAVA, SKILL_SPRING);
            assertThat(result.getGrades()).containsExactlyInAnyOrder(GRADE_SENIOR, GRADE_LEAD);
            assertThat(result.getRatePerHour()).isEqualByComparingTo(new BigDecimal("2500.00"));
        }

        @Test
        void shouldMapResumeProjects() {
            EmployeeResumeProfileDto result = mapper.fromEntity(entity);

            assertThat(result.getProjects()).hasSize(1);
            EmployeeResumeProfileProjectDto project = result.getProjects().get(0);
            assertThat(project.getName()).isEqualTo(PROJECT_NAME);
            assertThat(project.getDescription()).isNull();
            assertThat(project.getProgress()).isNull();
            assertThat(project.getOrganisation()).isNull();
            assertThat(project.getRole()).isNull();
            assertThat(project.getStartAt()).isNull();
            assertThat(project.getEndAt()).isNull();
            assertThat(project.getSkills()).containsExactly(SKILL_JAVA);
        }

        @Test
        void shouldReturnNullProjects_whenProjectsAreNull() {
            entity.setProjects(null);

            assertThat(mapper.fromEntity(entity).getProjects()).isNull();
        }

        @Test
        void shouldReturnEmptyProjects_whenProjectsAreEmpty() {
            entity.setProjects(Set.of());

            assertThat(mapper.fromEntity(entity).getProjects()).isEmpty();
        }

        @Test
        void shouldReturnNullSpecialization_whenSpecializationIsNull() {
            entity.setDevelopmentSpecialization(null);

            assertThat(mapper.fromEntity(entity).getDevelopmentSpecialization()).isNull();
        }

        @Test
        void shouldReturnEmptySkills_whenSkillsAreEmpty() {
            entity.setSkills(Set.of());

            assertThat(mapper.fromEntity(entity).getSkills()).isEmpty();
        }

        @Test
        void shouldReturnEmptyGrades_whenGradesAreEmpty() {
            entity.setGrades(Set.of());

            assertThat(mapper.fromEntity(entity).getGrades()).isEmpty();
        }

        @Test
        void shouldReturnNullRatePerHour_whenItIsNull() {
            entity.setRatePerHour(null);

            assertThat(mapper.fromEntity(entity).getRatePerHour()).isNull();
        }

        @Test
        void shouldThrowNpe_whenSkillsAreNull() {
            entity.setSkills(null);

            assertThatThrownBy(() -> mapper.fromEntity(entity))
                .isInstanceOf(NullPointerException.class);
        }

        @Test
        void shouldThrowNpe_whenGradesAreNull() {
            entity.setGrades(null);

            assertThatThrownBy(() -> mapper.fromEntity(entity))
                .isInstanceOf(NullPointerException.class);
        }

        @Test
        void shouldReturnNull_whenEntityIsNull() {
            assertThat(mapper.fromEntity(null)).isNull();
        }
    }

    // =====================================================================
    // toEntity
    // =====================================================================

    @Nested
    class ToEntity {

        @Test
        void shouldMapBasicFields() {
            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getName()).isEqualTo("Senior Developer");
            assertThat(result.getRatePerHour()).isEqualByComparingTo(new BigDecimal("4000.00"));
        }

        @Test
        void shouldNotSetId() {
            assertThat(mapper.toEntity(dto).getId()).isNull();
        }

        @Test
        void shouldNotSetEmployee() {
            assertThat(mapper.toEntity(dto).getEmployee()).isNull();
        }

        @Test
        void shouldIgnoreDevelopmentSpecialization() {
            assertThat(mapper.toEntity(dto).getDevelopmentSpecialization()).isNull();
        }

        @Test
        void shouldIgnoreGrades() {
            assertThat(mapper.toEntity(dto).getGrades()).isNull();
        }

        @Test
        void shouldIgnoreSkills() {
            assertThat(mapper.toEntity(dto).getSkills()).isNull();
        }

        @Test
        void shouldMapResumeProjects() {
            EmployeeResumeProfileProjectDto projectDto = new EmployeeResumeProfileProjectDto();
            projectDto.setName(PROJECT_NAME);
            dto.setProjects(List.of(projectDto));

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getProjects()).hasSize(1);
            EmployeeProfileProjectEntity project = result.getProjects().iterator().next();
            assertThat(project.getId()).isNull();
            assertThat(project.getName()).isEqualTo(PROJECT_NAME);
            assertThat(project.getOrganisation()).isNull();
            assertThat(project.getRole()).isNull();
            assertThat(project.getSkills()).isNull();
        }

        @Test
        void shouldReturnNullProjects_whenDtoProjectsAreNull() {
            dto.setProjects(null);

            assertThat(mapper.toEntity(dto).getProjects()).isNull();
        }

        @Test
        void shouldReturnEmptyProjects_whenDtoProjectsAreEmpty() {
            dto.setProjects(List.of());

            assertThat(mapper.toEntity(dto).getProjects()).isEmpty();
        }

        @Test
        void shouldMapNullFieldsAsNull() {
            EmployeeResumeProfileDto empty = new EmployeeResumeProfileDto();

            EmployeeProfileEntity result = mapper.toEntity(empty);

            assertThat(result.getName()).isNull();
            assertThat(result.getRatePerHour()).isNull();
            assertThat(result.getDevelopmentSpecialization()).isNull();
            assertThat(result.getGrades()).isNull();
            assertThat(result.getSkills()).isNull();
        }

        @Test
        void shouldReturnNull_whenDtoIsNull() {
            assertThat(mapper.toEntity(null)).isNull();
        }
    }

    // =====================================================================
    // mergeToEntity
    // =====================================================================

    @Nested
    class MergeToEntity {

        @Test
        void shouldUpdateBasicFields() {
            EmployeeProfileEntity existing = createFullEntity();
            existing.setName("Old Name");
            existing.setRatePerHour(new BigDecimal("1000.00"));

            EmployeeResumeProfileDto update = createFullDto();
            update.setName("New Name");
            update.setRatePerHour(new BigDecimal("2000.00"));

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getName()).isEqualTo("New Name");
            assertThat(existing.getRatePerHour()).isEqualByComparingTo(new BigDecimal("2000.00"));
        }

        @Test
        void shouldNotChangeId() {
            EmployeeProfileEntity existing = createFullEntity();
            existing.setId(20L);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getId()).isEqualTo(20L);
        }

        @Test
        void shouldNotChangeEmployee() {
            EmployeeEntity originalEmployee = new EmployeeEntity();
            EmployeeProfileEntity existing = createFullEntity();
            existing.setEmployee(originalEmployee);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getEmployee()).isSameAs(originalEmployee);
        }

        @Test
        void shouldNotChangeDevelopmentSpecialization() {
            DevelopmentSpecializationEntity originalSpecialization = new DevelopmentSpecializationEntity();
            originalSpecialization.setId(777L);
            originalSpecialization.setName("Другая специализация");

            EmployeeProfileEntity existing = createFullEntity();
            existing.setDevelopmentSpecialization(originalSpecialization);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getDevelopmentSpecialization()).isSameAs(originalSpecialization);
        }

        @Test
        void shouldNotChangeSkills() {
            Set<DevelopmentSkillEntity> originalSkills = new HashSet<>(Set.of(skillJava));
            EmployeeProfileEntity existing = createFullEntity();
            existing.setSkills(originalSkills);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSkills()).isSameAs(originalSkills);
        }

        @Test
        void shouldNotChangeGrades() {
            Set<DevelopmentGradeEntity> originalGrades = new HashSet<>(Set.of(gradeSenior));
            EmployeeProfileEntity existing = createFullEntity();
            existing.setGrades(originalGrades);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getGrades()).isSameAs(originalGrades);
        }

        @Test
        void shouldOverwriteProjects_whenDtoProjectsProvided() {
            EmployeeProfileEntity existing = createFullEntity();
            EmployeeResumeProfileProjectDto projectDto = new EmployeeResumeProfileProjectDto();
            projectDto.setName("Новый проект");
            EmployeeResumeProfileDto update = createFullDto();
            update.setProjects(List.of(projectDto));

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getProjects()).hasSize(1);
            assertThat(existing.getProjects().iterator().next().getName()).isEqualTo("Новый проект");
        }

        @Test
        void shouldClearProjects_whenDtoProjectsAreNull() {
            // Текущий контракт MapStruct:
            // entity.projects != null && dto.projects == null -> entity.setProjects(null)
            EmployeeProfileEntity existing = createFullEntity();
            assertThat(existing.getProjects()).isNotEmpty();

            EmployeeResumeProfileDto update = createFullDto();
            update.setProjects(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getProjects()).isNull();
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeProfileEntity existing = createFullEntity();
            existing.setName("Existing");
            existing.setRatePerHour(new BigDecimal("500.00"));

            EmployeeResumeProfileDto update = createFullDto();
            update.setName(null);
            update.setRatePerHour(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getName()).isNull();
            assertThat(existing.getRatePerHour()).isNull();
        }

        @Test
        void shouldReturnSameEntity_whenDtoIsNull() {
            EmployeeProfileEntity existing = createFullEntity();

            assertThat(mapper.mergeToEntity(null, existing)).isSameAs(existing);
        }
    }

    // =====================================================================
    // Фабричные методы
    // =====================================================================

    private EmployeeProfileEntity createFullEntity() {
        EmployeeProfileEntity e = new EmployeeProfileEntity();
        e.setId(1L);
        e.setName("Java Developer");
        e.setRatePerHour(new BigDecimal("2500.00"));
        e.setSkills(new HashSet<>(Set.of(skillJava, skillSpring)));
        e.setGrades(new HashSet<>(Set.of(gradeSenior, gradeLead)));
        e.setDevelopmentSpecialization(specialization);
        e.setProjects(existingProjects());
        return e;
    }

    private Set<EmployeeProfileProjectEntity> existingProjects() {
        EmployeeProfileProjectEntity project = new EmployeeProfileProjectEntity();
        project.setId(PROJECT_ID);
        project.setSkills(Set.of(skillJava));
        project.setName(PROJECT_NAME);
        return new HashSet<>(Set.of(project));
    }

    private EmployeeResumeProfileDto createFullDto() {
        EmployeeResumeProfileDto d = new EmployeeResumeProfileDto();
        d.setName("Senior Developer");
        d.setRatePerHour(new BigDecimal("4000.00"));
        d.setDevelopmentSpecialization("Frontend");
        d.setSkills(new HashSet<>(Set.of(SKILL_JAVA, SKILL_SPRING)));
        d.setGrades(new HashSet<>(Set.of(GRADE_SENIOR)));
        return d;
    }
}