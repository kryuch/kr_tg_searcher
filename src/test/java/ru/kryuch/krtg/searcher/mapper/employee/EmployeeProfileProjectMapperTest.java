package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.OrganisationEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.repository.OrganisationRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentRoleRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSkillRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeProfileProjectMapperTest {

    // ---- константы фикстур ----
    private static final Long ORG_ID = 100L;
    private static final Long ROLE_ID = 200L;
    private static final Long SKILL_JAVA_ID = 1L;
    private static final Long SKILL_SPRING_ID = 2L;

    // ---- SUT ----
    private EmployeeProfileProjectMapper mapper;

    // ---- моки ----
    private OrganisationRepository organisationRepository;
    private DevelopmentRoleRepository developmentRoleRepository;
    private DevelopmentSkillRepository developmentSkillRepository;

    // ---- общие фикстуры (создаются один раз в @BeforeEach, при необходимости переопределяются) ----
    private OrganisationEntity organisation;
    private DevelopmentRoleEntity role;
    private DevelopmentSkillEntity skillJava;
    private DevelopmentSkillEntity skillSpring;

    private EmployeeProfileProjectEntity entity;
    private EmployeeProfileProjectDto dto;

    @BeforeEach
    void setUp() {
        // ---- фикстуры сущностей ----
        organisation = new OrganisationEntity();
        organisation.setId(ORG_ID);
        organisation.setName("Ростелеком");

        role = new DevelopmentRoleEntity();
        role.setId(ROLE_ID);
        role.setName("Senior Java Developer");

        skillJava = new DevelopmentSkillEntity();
        skillJava.setId(SKILL_JAVA_ID);
        skillJava.setName("Java");

        skillSpring = new DevelopmentSkillEntity();
        skillSpring.setId(SKILL_SPRING_ID);
        skillSpring.setName("Spring");

        // ---- моки репозиториев ----
        organisationRepository = Mockito.mock(OrganisationRepository.class);
        // Общая заглушка: всё, чего нет в БД, -> пусто
        when(organisationRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(organisationRepository.findById(eq(ORG_ID))).thenReturn(Optional.of(organisation));

        developmentRoleRepository = Mockito.mock(DevelopmentRoleRepository.class);
        when(developmentRoleRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(developmentRoleRepository.findById(eq(ROLE_ID))).thenReturn(Optional.of(role));

        developmentSkillRepository = Mockito.mock(DevelopmentSkillRepository.class);
        // По умолчанию findAllById возвращает пустой список (для тестов, где скиллы не важны)
        when(developmentSkillRepository.findAllById(anyCollection())).thenReturn(List.of());

        // ---- SUT + инъекция ----
        mapper = Mappers.getMapper(EmployeeProfileProjectMapper.class);
        ReflectionTestUtils.setField(mapper, "organisationRepository", organisationRepository);
        ReflectionTestUtils.setField(mapper, "developmentRoleRepository", developmentRoleRepository);
        ReflectionTestUtils.setField(mapper, "developmentSkillRepository", developmentSkillRepository);

        // ---- общие entity/dto (полностью заполненные) ----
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
            EmployeeProfileProjectDto result = mapper.fromEntity(entity);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Разработка портала");
            assertThat(result.getDescription()).isEqualTo("Корпоративный портал");
            assertThat(result.getProgress()).isEqualTo("Завершён");
            assertThat(result.getOrganisationId()).isEqualTo(ORG_ID);
            assertThat(result.getRoleId()).isEqualTo(ROLE_ID);
            assertThat(result.getStartAt()).isEqualTo(LocalDate.of(2023, 1, 10));
            assertThat(result.getEndAt()).isEqualTo(LocalDate.of(2024, 6, 30));
            assertThat(result.getSkillIds()).containsExactlyInAnyOrder(SKILL_JAVA_ID, SKILL_SPRING_ID);
        }

        @Test
        void shouldReturnEmptySkillIds_whenSkillsAreNull() {
            entity.setSkills(null);

            assertThat(mapper.fromEntity(entity).getSkillIds()).isEmpty();
        }

        @Test
        void shouldReturnEmptySkillIds_whenSkillsAreEmpty() {
            entity.setSkills(Set.of());

            assertThat(mapper.fromEntity(entity).getSkillIds()).isEmpty();
        }

        @Test
        void shouldReturnNullOrganisationId_whenOrganisationIsNull() {
            entity.setOrganisation(null);

            assertThat(mapper.fromEntity(entity).getOrganisationId()).isNull();
        }

        @Test
        void shouldReturnNullRoleId_whenRoleIsNull() {
            entity.setRole(null);

            assertThat(mapper.fromEntity(entity).getRoleId()).isNull();
        }

        @Test
        void shouldReturnNullDates_whenTheyAreNull() {
            entity.setStartAt(null);
            entity.setEndAt(null);

            EmployeeProfileProjectDto result = mapper.fromEntity(entity);

            assertThat(result.getStartAt()).isNull();
            assertThat(result.getEndAt()).isNull();
        }

        @Test
        void shouldHandleAllNullRelationsAndSkills() {
            entity.setOrganisation(null);
            entity.setRole(null);
            entity.setSkills(null);

            EmployeeProfileProjectDto result = mapper.fromEntity(entity);

            assertThat(result.getOrganisationId()).isNull();
            assertThat(result.getRoleId()).isNull();
            assertThat(result.getSkillIds()).isEmpty();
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
        void shouldResolveOrganisationFromRepository() {
            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getOrganisation()).isSameAs(organisation);
            verify(organisationRepository).findById(ORG_ID);
        }

        @Test
        void shouldResolveRoleFromRepository_viaAfterMapping() {
            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getRole()).isSameAs(role);
            verify(developmentRoleRepository).findById(ROLE_ID);
        }

        @Test
        void shouldResolveSkillsFromRepository() {
            when(developmentSkillRepository.findAllById(eq(Set.of(SKILL_JAVA_ID, SKILL_SPRING_ID))))
                .thenReturn(List.of(skillJava, skillSpring));

            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getSkills())
                .extracting(DevelopmentSkillEntity::getId)
                .containsExactlyInAnyOrder(SKILL_JAVA_ID, SKILL_SPRING_ID);
        }

        @Test
        void shouldReturnEmptySkills_whenRepositoryReturnsEmpty() {
            // developmentSkillRepository по умолчанию возвращает List.of()
            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getSkills()).isEmpty();
        }

        @Test
        void shouldThrow_whenOrganisationNotFound() {
            dto.setOrganisationId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenOrganisationIdIsNull() {
            dto.setOrganisationId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenRoleNotFound() {
            dto.setRoleId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenRoleIdIsNull() {
            dto.setRoleId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldNotSetProfile() {
            EmployeeProfileProjectEntity result = mapper.toEntity(dto);

            assertThat(result.getProfile()).isNull();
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
            existing.setId(20L);
            existing.setName("Старое имя");
            existing.setDescription("Старое описание");
            existing.setProgress("Старый прогресс");
            existing.setStartAt(LocalDate.of(2020, 1, 1));
            existing.setEndAt(LocalDate.of(2021, 1, 1));

            EmployeeProfileProjectDto update = createFullDto();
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
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setOrganisation(originalOrganisation);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getOrganisation()).isSameAs(originalOrganisation);
            verify(organisationRepository, never()).findById(anyLong());
        }

        @Test
        void shouldNotChangeSkills() {
            Set<DevelopmentSkillEntity> originalSkills = Set.of(skillJava);
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setSkills(originalSkills);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSkills()).isSameAs(originalSkills);
            verify(developmentSkillRepository, never()).findAllById(anyCollection());
        }

        @Test
        void shouldOverwriteRoleFromRepository_viaAfterMapping() {
            DevelopmentRoleEntity oldRole = new DevelopmentRoleEntity();
            oldRole.setId(777L);
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setRole(oldRole);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getRole()).isSameAs(role);
            verify(developmentRoleRepository).findById(ROLE_ID);
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeProfileProjectEntity existing = createFullEntity();
            existing.setDescription("Описание");
            existing.setProgress("Прогресс");

            EmployeeProfileProjectDto update = createFullDto();
            update.setDescription(null);
            update.setProgress(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getDescription()).isNull();
            assertThat(existing.getProgress()).isNull();
        }

        @Test
        void shouldThrow_whenRoleNotFound() {
            EmployeeProfileProjectDto update = createFullDto();
            update.setRoleId(999L);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenRoleIdIsNull() {
            EmployeeProfileProjectDto update = createFullDto();
            update.setRoleId(null);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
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

    private EmployeeProfileProjectDto createFullDto() {
        EmployeeProfileProjectDto d = new EmployeeProfileProjectDto();
        d.setId(10L);
        d.setName("Новый проект");
        d.setDescription("Описание");
        d.setProgress("В работе");
        d.setOrganisationId(ORG_ID);
        d.setRoleId(ROLE_ID);
        d.setStartAt(LocalDate.of(2024, 1, 1));
        d.setEndAt(LocalDate.of(2024, 12, 31));
        d.setSkillIds(Set.of(SKILL_JAVA_ID, SKILL_SPRING_ID));
        return d;
    }
}