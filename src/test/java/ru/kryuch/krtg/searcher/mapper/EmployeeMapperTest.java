package ru.kryuch.krtg.searcher.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.EmployeeDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeProfileDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeContactEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeLanguageEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeProfileEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationCityEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationLanguageEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationStateEntity;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeEducationMapper;
import ru.kryuch.krtg.searcher.mapper.employee.EmployeeProfileMapper;
import ru.kryuch.krtg.searcher.type.ContactType;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeMapperTest {

    // ---- константы фикстур ----
    private static final Long STATE_ID = 7L;
    private static final Long CITY_ID = 68L;
    private static final Long LANGUAGE_ID = 7L;

    // ---- SUT ----
    private EmployeeMapper mapper;

    // ---- моки uses-мапперов ----
    private EmployeeProfileMapper employeeProfileMapper;
    private EmployeeEducationMapper employeeEducationMapper;

    // ---- общие фикстуры ----
    private LocationStateEntity state;
    private LocationCityEntity city;
    private LocationLanguageEntity language;

    private EmployeeEntity entity;
    private EmployeeDto dto;

    @BeforeEach
    void setUp() {
        state = new LocationStateEntity();
        state.setId(STATE_ID);
        state.setName("Россия");

        city = new LocationCityEntity();
        city.setId(CITY_ID);
        city.setName("Москва");
        city.setState(state);

        language = new LocationLanguageEntity();
        language.setId(LANGUAGE_ID);
        language.setName("русский");

        // ---- моки uses-мапперов ----
        employeeProfileMapper = Mockito.mock(EmployeeProfileMapper.class);
        when(employeeProfileMapper.fromEntity(any(EmployeeProfileEntity.class)))
            .thenReturn(new EmployeeProfileDto());
        when(employeeProfileMapper.toEntity(any(EmployeeProfileDto.class)))
            .thenReturn(new EmployeeProfileEntity());

        employeeEducationMapper = Mockito.mock(EmployeeEducationMapper.class);
        when(employeeEducationMapper.fromEntity(any(EmployeeEducationEntity.class)))
            .thenReturn(new EmployeeEducationDto());
        when(employeeEducationMapper.toEntity(any(EmployeeEducationDto.class)))
            .thenReturn(new EmployeeEducationEntity());

        // ---- SUT + инъекция ----
        EmployeeMapperImpl impl = new EmployeeMapperImpl();
        ReflectionTestUtils.setField(impl, "employeeProfileMapper", employeeProfileMapper);
        ReflectionTestUtils.setField(impl, "employeeEducationMapper", employeeEducationMapper);
        mapper = impl;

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
            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getLastName()).isEqualTo("Иванов");
            assertThat(result.getFirstName()).isEqualTo("Иван");
            assertThat(result.getMiddleName()).isEqualTo("Иванович");
            assertThat(result.getBirthDate()).isEqualTo(LocalDate.of(1990, 1, 1));
            assertThat(result.isMale()).isTrue();
            assertThat(result.getGender()).isEqualTo("Мужской");
            assertThat(result.getCitizenshipId()).isEqualTo(STATE_ID);
            assertThat(result.getCityId()).isEqualTo(CITY_ID);
            assertThat(result.getStateId()).isEqualTo(STATE_ID);
        }

        @Test
        void shouldMapContacts() {
            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getContacts()).hasSize(1);
            assertThat(result.getContacts().get(0).getValue()).isEqualTo("+7 999 123-45-67");
            assertThat(result.getContacts().get(0).getType()).isEqualTo(ContactType.PHONE);
        }

        @Test
        void shouldMapLanguages() {
            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getLanguages()).hasSize(1);
            assertThat(result.getLanguages().get(0).getLanguageId()).isEqualTo(LANGUAGE_ID);
            assertThat(result.getLanguages().get(0).getLevel()).isEqualTo("C2");
        }

        @Test
        void shouldMapFemaleGender() {
            entity.setIsMale(false);

            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.isMale()).isFalse();
            assertThat(result.getGender()).isEqualTo("Женский");
        }

        @Test
        void shouldReturnNullGender_whenIsMaleIsNull() {
            entity.setIsMale(null);

            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.isMale()).isFalse();
            assertThat(result.getGender()).isNull();
        }

        @Test
        void shouldReturnEmptyContacts_whenContactsAreNull() {
            entity.setContacts(null);

            assertThat(mapper.fromEntity(entity).getContacts()).isEmpty();
        }

        @Test
        void shouldReturnEmptyLanguages_whenLanguagesAreNull() {
            entity.setLanguages(null);

            assertThat(mapper.fromEntity(entity).getLanguages()).isEmpty();
        }

        @Test
        void shouldReturnNullCitizenshipId_whenCitizenshipIsNull() {
            entity.setCitizenship(null);

            assertThat(mapper.fromEntity(entity).getCitizenshipId()).isNull();
        }

        @Test
        void shouldReturnNullCityAndStateIds_whenCityIsNull() {
            entity.setCity(null);

            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getCityId()).isNull();
            assertThat(result.getStateId()).isNull();
        }

        @Test
        void shouldReturnNullStateId_whenCityStateIsNull() {
            city.setState(null);

            assertThat(mapper.fromEntity(entity).getStateId()).isNull();
        }

        @Test
        void shouldMapContactsWithUnknownTypeToOther() {
            EmployeeContactEntity contact = new EmployeeContactEntity();
            contact.setType("UNKNOWN_TYPE");
            contact.setValue("unknown");
            entity.setContacts(Set.of(contact));

            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getContacts()).hasSize(1);
            assertThat(result.getContacts().get(0).getType()).isEqualTo(ContactType.OTHER);
        }

        @Test
        void shouldMapContactsWithNullTypeToOther() {
            EmployeeContactEntity contact = new EmployeeContactEntity();
            contact.setType(null);
            contact.setValue("no-type");
            entity.setContacts(Set.of(contact));

            EmployeeDto result = mapper.fromEntity(entity);

            assertThat(result.getContacts()).hasSize(1);
            assertThat(result.getContacts().get(0).getType()).isEqualTo(ContactType.OTHER);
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
            EmployeeEntity result = mapper.toEntity(dto);

            assertThat(result.getLastName()).isEqualTo("Иванов");
            assertThat(result.getFirstName()).isEqualTo("Иван");
            assertThat(result.getMiddleName()).isEqualTo("Иванович");
            assertThat(result.getBirthDate()).isEqualTo(LocalDate.of(1990, 1, 1));
            assertThat(result.getIsMale()).isTrue();
        }

        @Test
        void shouldNotSetId() {
            assertThat(mapper.toEntity(dto).getId()).isNull();
        }

        @Test
        void shouldNotSetTimestamps() {
            EmployeeEntity result = mapper.toEntity(dto);

            assertThat(result.getCreatedAt()).isNull();
            assertThat(result.getUpdatedAt()).isNull();
        }

        @Test
        void shouldIgnoreCitizenship() {
            assertThat(mapper.toEntity(dto).getCitizenship()).isNull();
        }

        @Test
        void shouldIgnoreCity() {
            assertThat(mapper.toEntity(dto).getCity()).isNull();
        }

        @Test
        void shouldIgnoreContacts() {
            // contacts инициализированы как new HashSet<>() в EmployeeEntity,
            // MapStruct их не трогает (ignore = true) -> пусто
            assertThat(mapper.toEntity(dto).getContacts()).isEmpty();
        }

        @Test
        void shouldIgnoreLanguages() {
            assertThat(mapper.toEntity(dto).getLanguages()).isEmpty();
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
            EmployeeEntity existing = createFullEntity();
            existing.setLastName("Старое");
            existing.setFirstName("Старое");
            existing.setMiddleName("Старое");
            existing.setBirthDate(LocalDate.of(1900, 1, 1));
            existing.setIsMale(false);

            EmployeeDto update = createFullDto();
            update.setLastName("Новое");
            update.setFirstName("Новое");
            update.setMiddleName("Новое");
            update.setBirthDate(LocalDate.of(2000, 1, 1));
            update.setMale(true);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getLastName()).isEqualTo("Новое");
            assertThat(existing.getFirstName()).isEqualTo("Новое");
            assertThat(existing.getMiddleName()).isEqualTo("Новое");
            assertThat(existing.getBirthDate()).isEqualTo(LocalDate.of(2000, 1, 1));
            assertThat(existing.getIsMale()).isTrue();
        }

        @Test
        void shouldNotChangeId() {
            EmployeeEntity existing = createFullEntity();
            existing.setId(20L);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getId()).isEqualTo(20L);
        }

        @Test
        void shouldNotChangeCitizenship() {
            LocationStateEntity originalCitizenship = new LocationStateEntity();
            originalCitizenship.setId(999L);
            EmployeeEntity existing = createFullEntity();
            existing.setCitizenship(originalCitizenship);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getCitizenship()).isSameAs(originalCitizenship);
        }

        @Test
        void shouldNotChangeCity() {
            LocationCityEntity originalCity = new LocationCityEntity();
            originalCity.setId(999L);
            EmployeeEntity existing = createFullEntity();
            existing.setCity(originalCity);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getCity()).isSameAs(originalCity);
        }

        @Test
        void shouldNotChangeContacts() {
            Set<EmployeeContactEntity> originalContacts = new HashSet<>(existingContacts());
            EmployeeEntity existing = createFullEntity();
            existing.setContacts(originalContacts);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getContacts()).isSameAs(originalContacts);
        }

        @Test
        void shouldNotChangeLanguages() {
            Set<EmployeeLanguageEntity> originalLanguages = new HashSet<>(existingLanguages());
            EmployeeEntity existing = createFullEntity();
            existing.setLanguages(originalLanguages);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getLanguages()).isSameAs(originalLanguages);
        }

        @Test
        void shouldReturnSameEntity_whenDtoIsNull() {
            EmployeeEntity existing = createFullEntity();

            assertThat(mapper.mergeToEntity(null, existing)).isSameAs(existing);
        }
    }

    // =====================================================================
    // Фабричные методы
    // =====================================================================

    private EmployeeEntity createFullEntity() {
        EmployeeEntity e = new EmployeeEntity();
        e.setId(1L);
        e.setLastName("Иванов");
        e.setFirstName("Иван");
        e.setMiddleName("Иванович");
        e.setBirthDate(LocalDate.of(1990, 1, 1));
        e.setIsMale(true);
        e.setCitizenship(state);
        e.setCity(city);
        e.setContacts(new HashSet<>(existingContacts()));
        e.setLanguages(new HashSet<>(existingLanguages()));
        e.setProfiles(new HashSet<>());
        e.setEducations(new HashSet<>());
        return e;
    }

    private Set<EmployeeContactEntity> existingContacts() {
        EmployeeContactEntity contact = new EmployeeContactEntity();
        contact.setType(ContactType.PHONE.name());
        contact.setValue("+7 999 123-45-67");
        return Set.of(contact);
    }

    private Set<EmployeeLanguageEntity> existingLanguages() {
        EmployeeLanguageEntity languageEntity = new EmployeeLanguageEntity();
        languageEntity.setLanguage(language);
        languageEntity.setLevel("C2");
        return Set.of(languageEntity);
    }

    private EmployeeDto createFullDto() {
        return EmployeeDto.builder()
            .lastName("Иванов")
            .firstName("Иван")
            .middleName("Иванович")
            .birthDate(LocalDate.of(1990, 1, 1))
            .isMale(true)
            .citizenshipId(STATE_ID)
            .cityId(CITY_ID)
            .build();
    }
}