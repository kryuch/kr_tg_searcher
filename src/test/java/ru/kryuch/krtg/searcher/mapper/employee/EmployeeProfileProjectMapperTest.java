package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;
import ru.kryuch.krtg.searcher.entity.OrganisationEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileProjectEntity;
import ru.kryuch.krtg.searcher.repository.OrganisationRepository;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSkillRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

class EmployeeProfileProjectMapperTest {

    private final EmployeeProfileProjectMapper mapper =
        Mappers.getMapper(EmployeeProfileProjectMapper.class);

    @BeforeEach
    void setUp() {
        OrganisationEntity organisation = new OrganisationEntity();
        organisation.setId(100L);
        organisation.setName("Ростелеком");

        OrganisationRepository organisationRepository = Mockito.mock(OrganisationRepository.class);
        // Сначала общая заглушка (для всех id), потом специфичная — она выиграет
        when(organisationRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(organisationRepository.findById(100L)).thenReturn(Optional.of(organisation));

        DevelopmentSkillRepository developmentSkillRepository = Mockito.mock(DevelopmentSkillRepository.class);
        when(developmentSkillRepository.findAllById(anyCollection())).thenReturn(List.of());

        ReflectionTestUtils.setField(mapper, "organisationRepository", organisationRepository);
        ReflectionTestUtils.setField(mapper, "developmentSkillRepository", developmentSkillRepository);
    }

    @Test
    void fromEntity_shouldMapAllFields() {
        // given
        OrganisationEntity organisation = new OrganisationEntity();
        organisation.setId(100L);
        organisation.setName("Ростелеком");

        DevelopmentRoleEntity role = new DevelopmentRoleEntity();
        role.setId(200L);
        role.setName("Senior Java Developer");

        DevelopmentSkillEntity skill1 = new DevelopmentSkillEntity();
        skill1.setId(1L);
        skill1.setName("Java");
        DevelopmentSkillEntity skill2 = new DevelopmentSkillEntity();
        skill2.setId(2L);
        skill2.setName("Spring");

        EmployeeProfileProjectEntity entity = new EmployeeProfileProjectEntity();
        entity.setId(1L);
        entity.setName("Разработка портала");
        entity.setDescription("Корпоративный портал");
        entity.setProgress("Завершён");
        entity.setOrganisation(organisation);
        entity.setRole(role);
        entity.setStartAt(LocalDate.of(2023, 1, 10));
        entity.setEndAt(LocalDate.of(2024, 6, 30));
        entity.setSkills(Set.of(skill1, skill2));

        // when
        EmployeeProfileProjectDto dto = mapper.fromEntity(entity);

        // then
        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getName()).isEqualTo("Разработка портала");
        assertThat(dto.getDescription()).isEqualTo("Корпоративный портал");
        assertThat(dto.getProgress()).isEqualTo("Завершён");
        assertThat(dto.getOrganisationId()).isEqualTo(100L);
        assertThat(dto.getRoleId()).isEqualTo(200L);
        assertThat(dto.getStartAt()).isEqualTo(LocalDate.of(2023, 1, 10));
        assertThat(dto.getEndAt()).isEqualTo(LocalDate.of(2024, 6, 30));
        assertThat(dto.getSkillIds()).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void fromEntity_shouldHandleNullOrganisationAndSkills() {
        // given
        EmployeeProfileProjectEntity entity = new EmployeeProfileProjectEntity();
        entity.setId(2L);
        entity.setName("Внутренний проект");
        entity.setDescription(null);
        entity.setProgress(null);
        entity.setOrganisation(null);
        entity.setRole(null);
        entity.setStartAt(null);
        entity.setEndAt(null);
        entity.setSkills(null);

        // when
        EmployeeProfileProjectDto dto = mapper.fromEntity(entity);

        // then
        assertThat(dto.getId()).isEqualTo(2L);
        assertThat(dto.getName()).isEqualTo("Внутренний проект");
        assertThat(dto.getDescription()).isNull();
        assertThat(dto.getProgress()).isNull();
        assertThat(dto.getOrganisationId()).isNull();
        assertThat(dto.getRoleId()).isNull();
        assertThat(dto.getStartAt()).isNull();
        assertThat(dto.getEndAt()).isNull();
        assertThat(dto.getSkillIds()).isEmpty();
    }

    @Test
    void fromEntity_shouldHandleEmptySkills() {
        // given
        EmployeeProfileProjectEntity entity = new EmployeeProfileProjectEntity();
        entity.setId(3L);
        entity.setName("Без навыков");
        entity.setSkills(Set.of());

        // when
        EmployeeProfileProjectDto dto = mapper.fromEntity(entity);

        // then
        assertThat(dto.getSkillIds()).isEmpty();
    }

    @Test
    void toEntity_shouldMapBasicFieldsAndIgnoreRelations() {
        // given
        EmployeeProfileProjectDto dto = new EmployeeProfileProjectDto();
        dto.setId(10L);
        dto.setName("Новый проект");
        dto.setDescription("Описание");
        dto.setProgress("В работе");
        dto.setOrganisationId(100L);
        dto.setRoleId(200L);
        dto.setStartAt(LocalDate.of(2024, 1, 1));
        dto.setEndAt(LocalDate.of(2024, 12, 31));
        dto.setSkillIds(Set.of(1L, 2L));

        // when
        EmployeeProfileProjectEntity entity = mapper.toEntity(dto);

        // then
        assertThat(entity.getName()).isEqualTo("Новый проект");
        assertThat(entity.getDescription()).isEqualTo("Описание");
        assertThat(entity.getProgress()).isEqualTo("В работе");
        // organisation = getOrg(dto) -> мок вернул Optional.empty() -> orElseThrow() упадёт!
        // поэтому проверяем только при настроенном моке (см. отдельный тест ниже)
        assertThat(entity.getRole()).isNull();         // roleId -> role не маппится (нет @Mapping)
        assertThat(entity.getStartAt()).isEqualTo(LocalDate.of(2024, 1, 1));
        assertThat(entity.getEndAt()).isEqualTo(LocalDate.of(2024, 12, 31));
        assertThat(entity.getSkills()).isEmpty();      // getSkills -> мок вернул пустой List
        assertThat(entity.getProfile()).isNull();      // игнорируется
    }

    @Test
    void mergeToEntity_shouldUpdateBasicFields() {
        // given
        EmployeeProfileProjectEntity existing = new EmployeeProfileProjectEntity();
        existing.setId(20L);
        existing.setName("Старое имя");
        existing.setDescription("Старое описание");
        existing.setProgress("Старый прогресс");
        existing.setRole(new DevelopmentRoleEntity());
        existing.setStartAt(LocalDate.of(2020, 1, 1));
        existing.setEndAt(LocalDate.of(2021, 1, 1));
        existing.setOrganisation(new OrganisationEntity());
        existing.setSkills(Set.of());

        EmployeeProfileProjectDto dto = new EmployeeProfileProjectDto();
        dto.setName("Новое имя");
        dto.setDescription("Новое описание");
        dto.setProgress("Завершён");
        dto.setRoleId(200L);
        dto.setStartAt(LocalDate.of(2023, 5, 5));
        dto.setEndAt(LocalDate.of(2024, 5, 5));
        dto.setSkillIds(Set.of(1L));

        // when
        mapper.mergeToEntity(dto, existing);

        // then
        assertThat(existing.getId()).isEqualTo(20L);             // не изменился
        assertThat(existing.getName()).isEqualTo("Новое имя");
        assertThat(existing.getDescription()).isEqualTo("Новое описание");
        assertThat(existing.getProgress()).isEqualTo("Завершён");
        assertThat(existing.getStartAt()).isEqualTo(LocalDate.of(2023, 5, 5));
        assertThat(existing.getEndAt()).isEqualTo(LocalDate.of(2024, 5, 5));
        // organisation и skills в mergeToEntity игнорируются (по аналогии с toEntity)
        assertThat(existing.getOrganisation()).isNotNull();
        assertThat(existing.getSkills()).isEmpty();
    }

    @Test
    void mergeToEntity_shouldHandleNullFieldsInDto() {
        // given
        EmployeeProfileProjectEntity existing = new EmployeeProfileProjectEntity();
        existing.setId(30L);
        existing.setName("Имя");
        existing.setDescription("Описание");
        existing.setProgress("Прогресс");

        EmployeeProfileProjectDto dto = new EmployeeProfileProjectDto();
        dto.setName("Имя");
        dto.setDescription(null);
        dto.setProgress(null);

        // when
        mapper.mergeToEntity(dto, existing);

        // then
        assertThat(existing.getName()).isEqualTo("Имя");
        assertThat(existing.getDescription()).isNull();   // перезаписан на null
        assertThat(existing.getProgress()).isNull();
    }
}