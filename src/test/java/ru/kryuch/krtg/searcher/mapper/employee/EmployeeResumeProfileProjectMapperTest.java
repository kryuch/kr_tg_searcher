package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.OrganisationEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeResumeProfileProjectMapperTest {

    // ---- константы фикстур ----
    private static final String ORG_NAME = "Ростелеком";
    private static final String ROLE_NAME = "Senior Java Developer";
    private static final String SKILL_JAVA = "Java";
    private static final String SKILL_SPRING = "Spring";

    // ---- SUT ----
    private EmployeeResumeProfileProjectMapper mapper;

    // ---- общие фикстуры (создаются один раз в @BeforeEach) ----
    private OrganisationEntity organisation;
    private DevelopmentRoleEntity role;
    private DevelopmentSkillEntity skillJava;
    private DevelopmentSkillEntity skillSpring;

    private EmployeeProfileProjectEntity entity;
    private EmployeeResumeProfileProjectDto dto;

    @BeforeEach
    void setUp() {
        mapper = Mappers.getMapper(EmployeeResumeProfileProjectMapper.class);

        organisation = new OrganisationEntity();
        organisation.setId(100L);
        organisation.setName(ORG_NAME);

        role = new DevelopmentRoleEntity();
        role.setId(200L);
        role.setName(ROLE_NAME);

        skillJava = new DevelopmentSkillEntity();
        skillJava.setId(1L);
        skillJava.setName(SKILL_JAVA);

        skillSpring = new DevelopmentSkillEntity();
        skillSpring.setId(2L);
        skillSpring.setName(SKILL_SPRING);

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
            EmployeeResumeProfileProjectDto result = mapper.fromEntity(entity);

            assertThat(result.getName()).isEqualTo("Разработка портала");
            assertThat(result.getDescription()).isEqualTo("Корпоративный портал");
            assertThat(result.getProgress()).isEqualTo("Завершён");
            assertThat(result.getOrganisation()).isEqualTo(ORG_NAME);
            assertThat(result.getRole()).isEqualTo(ROLE_NAME);
            assertThat(result.getStartAt()).isEqualTo(LocalDate.of(2023, 1, 10));
            assertThat(result.getEndAt()).isEqualTo(LocalDate.of(2024, 6, 30));
            assertThat(result.getSkills()).containsExactlyInAnyOrder(SKILL_JAVA, SKILL_SPRING);
        }

        @Test
        void shouldReturnNullOrganisation_whenOrganisationIsNull() {
            entity.setOrganisation(null);

            assertThat(mapper.fromEntity(entity).getOrganisation()).isNull();
        }

        @Test
        void shouldReturnNullRole_whenRoleIsNull() {
            entity.setRole(null);

            assertThat(mapper.fromEntity(entity).getRole()).isNull();
        }

        @Test
        void shouldReturnNullDates_whenTheyAreNull() {
            entity.setStartAt(null);
            entity.setEndAt(null);

            EmployeeResumeProfileProjectDto result = mapper.fromEntity(entity);

            assertThat(result.getStartAt()).isNull();
            assertThat(result.getEndAt()).isNull();
        }

        @Test
        void shouldReturnEmptySkills_whenSkillsAreEmpty() {
            entity.setSkills(Set.of());

            assertThat(mapper.fromEntity(entity).getSkills()).isEmpty();
        }

        /**
         * Текущий контракт: @AfterMapping не делает null-check для skills,
         * поэтому null-skills приводят к NPE. Тест фиксирует это поведение.
         *
         * Если в будущем маппер будет доработан (например, null-safe),
         * этот тест нужно заменить на assertThat(...).isEmpty().
         */
        @Test
        void shouldThrowNpe_whenSkillsAreNull() {
            entity.setSkills(null);

            assertThatThrownBy(() -> mapper.fromEntity(entity))
                .isInstanceOf(NullPointerException.class);
        }
    }

    // =====================================================================
    // toEntity
    // =====================================================================

    @Nested
    class ToEntity {

        @Test
        void shouldMapBasicFields() {
            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getName()).isEqualTo("Новый проект");
            assertThat(result.getDescription()).isEqualTo("Описание");
            assertThat(result.getProgress()).isEqualTo("В работе");
            assertThat(result.getStartAt()).isEqualTo(LocalDate.of(2024, 1, 1));
            assertThat(result.getEndAt()).isEqualTo(LocalDate.of(2024, 12, 31));
        }

        @Test
        void shouldIgnoreOrganisation() {
            assertThat(mapper.toEntity(dto).getOrganisation()).isNull();
        }

        @Test
        void shouldIgnoreRole() {
            assertThat(mapper.toEntity(dto).getRole()).isNull();
        }

        @Test
        void shouldIgnoreSkills() {
            assertThat(mapper.toEntity(dto).getSkills()).isNull();
        }

        @Test
        void shouldNotSetProfile() {
            assertThat(mapper.toEntity(dto).getProfile()).isNull();
        }

        @Test
        void shouldNotSetId() {
            assertThat(mapper.toEntity(dto).getId()).isNull();
        }

        @Test
        void shouldMapNullFieldsAsNull() {
            EmployeeResumeProfileProjectDto empty = new EmployeeResumeProfileProjectDto();

            EmployeeProfileProjectEntity result = mapper.toEntity(empty);

            assertThat(result.getName()).isNull();
            assertThat(result.getDescription()).isNull();
            assertThat(result.getProgress()).isNull();
            assertThat(result.getStartAt()).isNull();
            assertThat(result.getEndAt()).isNull();
        }
    }

    // =====================================================================
    // mergeToEntity
    // =====================================================================

    @Nested
    class MergeToEntity {

        @Test
        void shouldUpdateBasicFields() {
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setName("Старое имя");
            existing.setDescription("Старое описание");
            existing.setProgress("Старый прогресс");
            existing.setStartAt(LocalDate.of(2020, 1, 1));
            existing.setEndAt(LocalDate.of(2021, 1, 1));

            EmployeeResumeProfileProjectDto update = createFullDto();
            update.setName("Новое имя");
            update.setDescription("Новое описание");
            update.setProgress("Завершён");
            update.setStartAt(LocalDate.of(2023, 5, 5));
            update.setEndAt(LocalDate.of(2024, 5, 5));

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getName()).isEqualTo("Новое имя");
            assertThat(existing.getDescription()).isEqualTo("Новое описание");
            assertThat(existing.getProgress()).isEqualTo("Завершён");
            assertThat(existing.getStartAt()).isEqualTo(LocalDate.of(2023, 5, 5));
            assertThat(existing.getEndAt()).isEqualTo(LocalDate.of(2024, 5, 5));
        }

        @Test
        void shouldNotChangeId() {
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setId(20L);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getId()).isEqualTo(20L);
        }

        @Test
        void shouldNotChangeProfile() {
            EmployeeProfileEntity originalProfile = new EmployeeProfileEntity();
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setProfile(originalProfile);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getProfile()).isSameAs(originalProfile);
        }

        @Test
        void shouldNotChangeOrganisation() {
            OrganisationEntity originalOrganisation = new OrganisationEntity();
            originalOrganisation.setId(999L);
            originalOrganisation.setName("Другая организация");
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setOrganisation(originalOrganisation);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getOrganisation()).isSameAs(originalOrganisation);
        }

        @Test
        void shouldNotChangeRole() {
            DevelopmentRoleEntity originalRole = new DevelopmentRoleEntity();
            originalRole.setId(777L);
            originalRole.setName("Другая роль");
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setRole(originalRole);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getRole()).isSameAs(originalRole);
        }

        @Test
        void shouldNotChangeSkills() {
            Set<DevelopmentSkillEntity> originalSkills = Set.of(skillJava);
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setSkills(originalSkills);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSkills()).isSameAs(originalSkills);
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setDescription("Описание");
            existing.setProgress("Прогресс");

            EmployeeResumeProfileProjectDto update = createFullDto();
            update.setDescription(null);
            update.setProgress(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getDescription()).isNull();
            assertThat(existing.getProgress()).isNull();
        }

        @Test
        void shouldWork_whenExistingEntityHasNullSkills() {
            // @AfterMapping в этом маппере не вызывается для toEntity/mergeToEntity
            // (он привязан к @MappingTarget EmployeeResumeProfileProjectDto),
            // поэтому null-skills в entity не должны ломать merge.
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setSkills(null);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSkills()).isNull();
        }
    }

    // =====================================================================
    // Фабричные методы (одно место для создания фикстур)
    // =====================================================================

    private EmployeeProfileProjectEntity createFullEntity() {
        EmployeeProfileProjectEntity e = new EmployeeProfileProjectEntity();
        e.setId(1L);
        e.setName("Разработка портала");
        e.setDescription("Корпоративный портал");
        e.setProgress("Завершён");
        e.setOrganisation(organisation);
        e.setRole(role);
        e.setStartAt(LocalDate.of(2023, 1, 10));
        e.setEndAt(LocalDate.of(2024, 6, 30));
        e.setSkills(Set.of(skillJava, skillSpring));
        return e;
    }

    private EmployeeResumeProfileProjectDto createFullDto() {
        EmployeeResumeProfileProjectDto d = new EmployeeResumeProfileProjectDto();
        d.setName("Новый проект");
        d.setDescription("Описание");
        d.setProgress("В работе");
        d.setOrganisation("Новая организация");
        d.setRole("Новая роль");
        d.setStartAt(LocalDate.of(2024, 1, 1));
        d.setEndAt(LocalDate.of(2024, 12, 31));
        d.setSkills(Set.of(SKILL_JAVA, SKILL_SPRING));
        return d;
    }
}