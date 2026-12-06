package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentGradeEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSpecializationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentGradeRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSkillRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSpecializationRepository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeProfileMapperTest {

    // ---- константы фикстур ----
    private static final Long SPECIALIZATION_ID = 300L;
    private static final Long SKILL_JAVA_ID = 1L;
    private static final Long SKILL_SPRING_ID = 2L;
    private static final Long GRADE_SENIOR_ID = 10L;
    private static final Long GRADE_LEAD_ID = 11L;
    private static final Long PROJECT_ID = 500L;

    // ---- SUT ----
    private EmployeeProfileMapper mapper;

    // ---- моки репозиториев / uses-мапперов ----
    private DevelopmentGradeRepository developmentGradeRepository;
    private DevelopmentSkillRepository developmentSkillRepository;
    private DevelopmentSpecializationRepository developmentSpecializationRepository;
    private EmployeeProfileProjectMapper employeeProfileProjectMapper;

    // ---- общие фикстуры (создаются один раз в @BeforeEach) ----
    private DevelopmentSpecializationEntity specialization;
    private DevelopmentSkillEntity skillJava;
    private DevelopmentSkillEntity skillSpring;
    private DevelopmentGradeEntity gradeSenior;
    private DevelopmentGradeEntity gradeLead;

    private EmployeeProfileEntity entity;
    private EmployeeProfileDto dto;

    @BeforeEach
    void setUp() {
        // ---- фикстуры справочников ----
        specialization = new DevelopmentSpecializationEntity();
        specialization.setId(SPECIALIZATION_ID);
        specialization.setName("Backend");

        skillJava = new DevelopmentSkillEntity();
        skillJava.setId(SKILL_JAVA_ID);
        skillJava.setName("Java");

        skillSpring = new DevelopmentSkillEntity();
        skillSpring.setId(SKILL_SPRING_ID);
        skillSpring.setName("Spring");

        gradeSenior = new DevelopmentGradeEntity();
        gradeSenior.setId(GRADE_SENIOR_ID);
        gradeSenior.setName("Senior");

        gradeLead = new DevelopmentGradeEntity();
        gradeLead.setId(GRADE_LEAD_ID);
        gradeLead.setName("Lead");

        // ---- моки репозиториев ----
        developmentGradeRepository = Mockito.mock(DevelopmentGradeRepository.class);
        when(developmentGradeRepository.findAllById(anyCollection())).thenReturn(List.of());

        developmentSkillRepository = Mockito.mock(DevelopmentSkillRepository.class);
        when(developmentSkillRepository.findAllById(anyCollection())).thenReturn(List.of());

        developmentSpecializationRepository = Mockito.mock(DevelopmentSpecializationRepository.class);
        when(developmentSpecializationRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(developmentSpecializationRepository.findById(eq(SPECIALIZATION_ID)))
            .thenReturn(Optional.of(specialization));

        // ---- uses-маппер ----
        employeeProfileProjectMapper = Mockito.mock(EmployeeProfileProjectMapper.class);

        // fromEntityList используется в EmployeeProfileMapperImpl.fromEntity
        // (MapStruct делегирует маппинг коллекции uses-мапперу, если у него есть подходящий метод)
        when(employeeProfileProjectMapper.fromEntityList(nullable(Collection.class)))
            .thenAnswer(inv -> {
                Collection<EmployeeProfileProjectEntity> input = inv.getArgument(0);
                if (input == null) {
                    return null;
                }
                return input.stream()
                    .map(e -> {
                        EmployeeProfileProjectDto d = new EmployeeProfileProjectDto();
                        d.setId(e.getId());
                        d.setName(e.getName());
                        return d;
                    })
                    .collect(Collectors.toList());
            });

        // fromEntity — на случай прямых вызовов
        when(employeeProfileProjectMapper.fromEntity(any(EmployeeProfileProjectEntity.class)))
            .thenAnswer(inv -> {
                EmployeeProfileProjectEntity e = inv.getArgument(0);
                EmployeeProfileProjectDto d = new EmployeeProfileProjectDto();
                d.setId(e.getId());
                d.setName(e.getName());
                return d;
            });

        // toEntity — используется в EmployeeProfileMapperImpl.toEntity/mergeToEntity
        // (для маппинга List<Dto> -> Set<Entity> MapStruct генерирует цикл и вызывает toEntity поэлементно)
        when(employeeProfileProjectMapper.toEntity(any(EmployeeProfileProjectDto.class)))
            .thenAnswer(inv -> {
                EmployeeProfileProjectDto d = inv.getArgument(0);
                EmployeeProfileProjectEntity e = new EmployeeProfileProjectEntity();
                e.setId(d.getId());
                e.setName(d.getName());
                return e;
            });

        // ---- SUT + инъекция ----
        mapper = Mappers.getMapper(EmployeeProfileMapper.class);
        ReflectionTestUtils.setField(mapper, "developmentGradeRepository", developmentGradeRepository);
        ReflectionTestUtils.setField(mapper, "developmentSkillRepository", developmentSkillRepository);
        ReflectionTestUtils.setField(mapper, "developmentSpecializationRepository", developmentSpecializationRepository);
        ReflectionTestUtils.setField(mapper, "employeeProfileProjectMapper", employeeProfileProjectMapper);

        // ---- общие entity/dto ----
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
            EmployeeProfileDto result = mapper.fromEntity(entity);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("Java Developer");
            assertThat(result.getRatePerHour()).isEqualByComparingTo(new BigDecimal("2500.00"));
            assertThat(result.getSkillIds()).containsExactlyInAnyOrder(SKILL_JAVA_ID, SKILL_SPRING_ID);
            assertThat(result.getGradeIds()).containsExactlyInAnyOrder(GRADE_SENIOR_ID, GRADE_LEAD_ID);
            assertThat(result.getDevelopmentSpecializationId()).isEqualTo(SPECIALIZATION_ID);
            assertThat(result.getProjects()).hasSize(1);
            assertThat(result.getProjects().get(0).getId()).isEqualTo(PROJECT_ID);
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
        void shouldReturnEmptyGradeIds_whenGradesAreNull() {
            entity.setGrades(null);

            assertThat(mapper.fromEntity(entity).getGradeIds()).isEmpty();
        }

        @Test
        void shouldReturnEmptyGradeIds_whenGradesAreEmpty() {
            entity.setGrades(Set.of());

            assertThat(mapper.fromEntity(entity).getGradeIds()).isEmpty();
        }

        @Test
        void shouldReturnNullSpecializationId_whenSpecializationIsNull() {
            entity.setDevelopmentSpecialization(null);

            assertThat(mapper.fromEntity(entity).getDevelopmentSpecializationId()).isNull();
        }

        @Test
        void shouldReturnNullProjects_whenProjectsAreNull() {
            entity.setProjects(null);

            // MapStruct делегирует маппинг коллекции в employeeProfileProjectMapper.fromEntityList,
            // который возвращает null при null-входе (настроено в setUp)
            assertThat(mapper.fromEntity(entity).getProjects()).isNull();
        }

        @Test
        void shouldReturnEmptyProjects_whenProjectsAreEmpty() {
            entity.setProjects(Set.of());

            assertThat(mapper.fromEntity(entity).getProjects()).isEmpty();
        }

        @Test
        void shouldReturnNullRatePerHour_whenItIsNull() {
            entity.setRatePerHour(null);

            assertThat(mapper.fromEntity(entity).getRatePerHour()).isNull();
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
        void shouldIgnoreId() {
            assertThat(mapper.toEntity(dto).getId()).isNull();
        }

        @Test
        void shouldIgnoreEmployee() {
            assertThat(mapper.toEntity(dto).getEmployee()).isNull();
        }

        @Test
        void shouldResolveSpecializationFromRepository_viaAfterMapping() {
            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getDevelopmentSpecialization()).isSameAs(specialization);
            verify(developmentSpecializationRepository).findById(SPECIALIZATION_ID);
        }

        @Test
        void shouldResolveSkillsFromRepository() {
            when(developmentSkillRepository.findAllById(eq(Set.of(SKILL_JAVA_ID, SKILL_SPRING_ID))))
                .thenReturn(List.of(skillJava, skillSpring));

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getSkills())
                .extracting(DevelopmentSkillEntity::getId)
                .containsExactlyInAnyOrder(SKILL_JAVA_ID, SKILL_SPRING_ID);
        }

        @Test
        void shouldResolveGradesFromRepository() {
            when(developmentGradeRepository.findAllById(eq(Set.of(GRADE_SENIOR_ID))))
                .thenReturn(List.of(gradeSenior));

            dto.setGradeIds(Set.of(GRADE_SENIOR_ID));

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getGrades())
                .extracting(DevelopmentGradeEntity::getId)
                .containsExactlyInAnyOrder(GRADE_SENIOR_ID);
        }

        @Test
        void shouldMapProjects_viaUsesMapper() {
            EmployeeProfileProjectDto projectDto = new EmployeeProfileProjectDto();
            projectDto.setId(PROJECT_ID);
            projectDto.setName("Разработка портала");
            dto.setProjects(List.of(projectDto));

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getProjects()).hasSize(1);
            assertThat(result.getProjects().iterator().next().getId()).isEqualTo(PROJECT_ID);
            verify(employeeProfileProjectMapper).toEntity(projectDto);
        }

        @Test
        void shouldReturnNullProjects_whenDtoProjectsAreNull() {
            dto.setProjects(null);

            assertThat(mapper.toEntity(dto).getProjects()).isNull();
        }

        @Test
        void shouldThrow_whenSpecializationNotFound() {
            dto.setDevelopmentSpecializationId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenSpecializationIdIsNull() {
            dto.setDevelopmentSpecializationId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenSkillRepositoryReturnsNullList() {
            when(developmentSkillRepository.findAllById(anyCollection())).thenReturn(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NullPointerException.class);
        }

        @Test
        void shouldReturnNull_whenDtoIsNull() {
            assertThat(mapper.toEntity(null)).isNull();
        }

        // --- ToEntity ---
        @Test
        void shouldNotMapProjects_theyAreSyncedInHelper() {
            EmployeeProfileProjectDto projectDto = new EmployeeProfileProjectDto();
            projectDto.setId(PROJECT_ID);
            dto.setProjects(List.of(projectDto));

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getProjects()).isNull();
            verify(employeeProfileProjectMapper, never()).toEntity(any(EmployeeProfileProjectDto.class));
        }

        @Test
        void shouldSetNullSpecialization_whenSpecializationIdIsNull() {
            dto.setDevelopmentSpecializationId(null);

            assertThat(mapper.toEntity(dto).getDevelopmentSpecialization()).isNull();
            verify(developmentSpecializationRepository, never()).findById(anyLong());
        }

        @Test
        void shouldReturnEmptySkillsAndGrades_whenIdsAreNull() {
            dto.setSkillIds(null);
            dto.setGradeIds(null);

            EmployeeProfileEntity result = mapper.toEntity(dto);

            assertThat(result.getSkills()).isEmpty();
            assertThat(result.getGrades()).isEmpty();
            verify(developmentSkillRepository, never()).findAllById(anyCollection());
            verify(developmentGradeRepository, never()).findAllById(anyCollection());
        }

        // --- MergeToEntity ---
        @Test
        void shouldOverwriteGradesFromRepository() {
            when(developmentGradeRepository.findAllById(eq(Set.of(GRADE_SENIOR_ID))))
                .thenReturn(List.of(gradeSenior));
            EmployeeProfileEntity existing = createFullEntity(); // Senior + Lead

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getGrades())
                .extracting(DevelopmentGradeEntity::getId)
                .containsExactly(GRADE_SENIOR_ID);
        }

        @Test
        void shouldNotTouchProjects() {
            EmployeeProfileEntity existing = createFullEntity();
            Set<EmployeeProfileProjectEntity> original = existing.getProjects();
            EmployeeProfileProjectDto projectDto = new EmployeeProfileProjectDto();
            projectDto.setId(777L);
            dto.setProjects(List.of(projectDto));

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getProjects()).isSameAs(original);
            verify(employeeProfileProjectMapper, never()).toEntity(any(EmployeeProfileProjectDto.class));
        }

        @Test
        void shouldKeepProjects_whenDtoProjectsAreNull() {
            EmployeeProfileEntity existing = createFullEntity();
            Set<EmployeeProfileProjectEntity> original = existing.getProjects();
            dto.setProjects(null);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getProjects()).isSameAs(original);
        }

        @Test
        void shouldClearSpecialization_whenSpecializationIdIsNull() {
            dto.setDevelopmentSpecializationId(null);
            EmployeeProfileEntity existing = createFullEntity();

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getDevelopmentSpecialization()).isNull();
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
            existing.setId(20L);
            existing.setName("Old Name");
            existing.setRatePerHour(new BigDecimal("1000.00"));

            EmployeeProfileDto update = createFullDto();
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
        void shouldNotChangeGrades() {
            Set<DevelopmentGradeEntity> originalGrades = Set.of(gradeSenior);
            EmployeeProfileEntity existing = createFullEntity();
            existing.setGrades(originalGrades);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getGrades()).isSameAs(originalGrades);
            verify(developmentGradeRepository, never()).findAllById(anyCollection());
        }

        @Test
        void shouldOverwriteSkillsFromRepository() {
            // в mergeToEntity есть @Mapping(target = "skills", expression = "java(getSkills(...))")
            when(developmentSkillRepository.findAllById(eq(Set.of(SKILL_JAVA_ID, SKILL_SPRING_ID))))
                .thenReturn(List.of(skillJava, skillSpring));

            EmployeeProfileEntity existing = createFullEntity();
            existing.setSkills(Set.of());

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSkills())
                .extracting(DevelopmentSkillEntity::getId)
                .containsExactlyInAnyOrder(SKILL_JAVA_ID, SKILL_SPRING_ID);
        }

        @Test
        void shouldOverwriteSpecializationFromRepository_viaAfterMapping() {
            DevelopmentSpecializationEntity oldSpecialization = new DevelopmentSpecializationEntity();
            oldSpecialization.setId(777L);
            EmployeeProfileEntity existing = createFullEntity();
            existing.setDevelopmentSpecialization(oldSpecialization);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getDevelopmentSpecialization()).isSameAs(specialization);
            verify(developmentSpecializationRepository).findById(SPECIALIZATION_ID);
        }

        @Test
        void shouldOverwriteProjects_whenDtoProjectsProvided() {
            EmployeeProfileEntity existing = createFullEntity();
            EmployeeProfileProjectDto projectDto = new EmployeeProfileProjectDto();
            projectDto.setId(777L);
            projectDto.setName("Новый проект");

            EmployeeProfileDto update = createFullDto();
            update.setProjects(List.of(projectDto));

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getProjects()).hasSize(1);
            assertThat(existing.getProjects().iterator().next().getId()).isEqualTo(777L);
        }

        @Test
        void shouldClearProjects_whenDtoProjectsAreNull() {
            // Текущий контракт MapStruct:
            // entity.projects != null && dto.projects == null -> entity.setProjects(null)
            EmployeeProfileEntity existing = createFullEntity();
            assertThat(existing.getProjects()).isNotEmpty();

            EmployeeProfileDto update = createFullDto();
            update.setProjects(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getProjects()).isNull();
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeProfileEntity existing = createFullEntity();
            existing.setName("Existing");
            existing.setRatePerHour(new BigDecimal("500.00"));

            EmployeeProfileDto update = createFullDto();
            update.setName(null);
            update.setRatePerHour(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getName()).isNull();
            assertThat(existing.getRatePerHour()).isNull();
        }

        @Test
        void shouldThrow_whenSpecializationNotFound() {
            EmployeeProfileDto update = createFullDto();
            update.setDevelopmentSpecializationId(999L);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenSpecializationIdIsNull() {
            EmployeeProfileDto update = createFullDto();
            update.setDevelopmentSpecializationId(null);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldReturnSameEntity_whenDtoIsNull() {
            EmployeeProfileEntity existing = createFullEntity();

            assertThat(mapper.mergeToEntity(null, existing)).isSameAs(existing);
        }
    }

    // =====================================================================
    // Фабричные методы (одно место для создания фикстур)
    // =====================================================================

    private EmployeeProfileEntity createFullEntity() {
        EmployeeProfileProjectEntity project = new EmployeeProfileProjectEntity();
        project.setId(PROJECT_ID);
        project.setName("Разработка портала");

        EmployeeProfileEntity e = new EmployeeProfileEntity();
        e.setId(1L);
        e.setName("Java Developer");
        e.setRatePerHour(new BigDecimal("2500.00"));
        e.setSkills(new HashSet<>(Set.of(skillJava, skillSpring)));
        e.setGrades(new HashSet<>(Set.of(gradeSenior, gradeLead)));
        e.setDevelopmentSpecialization(specialization);
        e.setProjects(new HashSet<>(Set.of(project)));
        return e;
    }

    private EmployeeProfileDto createFullDto() {
        EmployeeProfileDto d = new EmployeeProfileDto();
        d.setId(10L);
        d.setName("Senior Developer");
        d.setRatePerHour(new BigDecimal("4000.00"));
        d.setSkillIds(Set.of(SKILL_JAVA_ID, SKILL_SPRING_ID));
        d.setGradeIds(Set.of(GRADE_SENIOR_ID));
        d.setDevelopmentSpecializationId(SPECIALIZATION_ID);
        return d;
    }
}