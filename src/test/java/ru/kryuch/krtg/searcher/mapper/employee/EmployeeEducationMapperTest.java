package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeEducationDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationDegreeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationSpecialtyEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationTypeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationUniversityEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;
import ru.kryuch.krtg.searcher.repository.education.EducationDegreeRepository;
import ru.kryuch.krtg.searcher.repository.education.EducationSpecialtyRepository;
import ru.kryuch.krtg.searcher.repository.education.EducationTypeRepository;
import ru.kryuch.krtg.searcher.repository.education.EducationUniversityRepository;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeEducationMapperTest {

    // ---- константы фикстур ----
    private static final Long UNIVERSITY_ID = 1L;
    private static final Long EDUCATION_TYPE_ID = 2L;
    private static final Long SPECIALITY_ID = 3L;
    private static final Long DEGREE_ID = 4L;

    // ---- SUT ----
    private EmployeeEducationMapper mapper;

    // ---- моки репозиториев ----
    private EducationUniversityRepository universityRepository;
    private EducationTypeRepository educationTypeRepository;
    private EducationSpecialtyRepository specialtyRepository;
    private EducationDegreeRepository degreeRepository;

    // ---- общие фикстуры (создаются один раз в @BeforeEach) ----
    private EducationUniversityEntity university;
    private EducationTypeEntity educationType;
    private EducationSpecialtyEntity specialty;
    private EducationDegreeEntity degree;

    private EmployeeEducationEntity entity;
    private EmployeeEducationDto dto;

    @BeforeEach
    void setUp() {
        // ---- справочники ----
        university = new EducationUniversityEntity();
        university.setId(UNIVERSITY_ID);
        university.setName("Harvard University");

        educationType = new EducationTypeEntity();
        educationType.setId(EDUCATION_TYPE_ID);
        educationType.setName("Bachelor");

        specialty = new EducationSpecialtyEntity();
        specialty.setId(SPECIALITY_ID);
        specialty.setName("Computer Science");

        degree = new EducationDegreeEntity();
        degree.setId(DEGREE_ID);
        degree.setName("Bachelor of Science");

        // ---- моки репозиториев ----
        universityRepository = Mockito.mock(EducationUniversityRepository.class);
        when(universityRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(universityRepository.findById(eq(UNIVERSITY_ID))).thenReturn(Optional.of(university));

        educationTypeRepository = Mockito.mock(EducationTypeRepository.class);
        when(educationTypeRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(educationTypeRepository.findById(eq(EDUCATION_TYPE_ID))).thenReturn(Optional.of(educationType));

        specialtyRepository = Mockito.mock(EducationSpecialtyRepository.class);
        when(specialtyRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(specialtyRepository.findById(eq(SPECIALITY_ID))).thenReturn(Optional.of(specialty));

        degreeRepository = Mockito.mock(EducationDegreeRepository.class);
        when(degreeRepository.findById(anyLong())).thenReturn(Optional.empty());
        when(degreeRepository.findById(eq(DEGREE_ID))).thenReturn(Optional.of(degree));

        // ---- SUT + инъекция ----
        mapper = Mappers.getMapper(EmployeeEducationMapper.class);
        ReflectionTestUtils.setField(mapper, "universityRepository", universityRepository);
        ReflectionTestUtils.setField(mapper, "educationTypeRepository", educationTypeRepository);
        ReflectionTestUtils.setField(mapper, "specialtyRepository", specialtyRepository);
        ReflectionTestUtils.setField(mapper, "degreeRepository", degreeRepository);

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
            EmployeeEducationDto result = mapper.fromEntity(entity);

            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getUniversityId()).isEqualTo(UNIVERSITY_ID);
            assertThat(result.getEducationTypeId()).isEqualTo(EDUCATION_TYPE_ID);
            assertThat(result.getSpecialityId()).isEqualTo(SPECIALITY_ID);
            assertThat(result.getDegreeId()).isEqualTo(DEGREE_ID);
            assertThat(result.getStartYear()).isEqualTo(2015);
            assertThat(result.getEndYear()).isEqualTo(2019);
        }

        @Test
        void shouldReturnNullUniversityId_whenUniversityIsNull() {
            entity.setUniversity(null);

            assertThat(mapper.fromEntity(entity).getUniversityId()).isNull();
        }

        @Test
        void shouldReturnNullEducationTypeId_whenEducationTypeIsNull() {
            entity.setEducationType(null);

            assertThat(mapper.fromEntity(entity).getEducationTypeId()).isNull();
        }

        @Test
        void shouldReturnNullSpecialityId_whenSpecialityIsNull() {
            entity.setSpeciality(null);

            assertThat(mapper.fromEntity(entity).getSpecialityId()).isNull();
        }

        @Test
        void shouldReturnNullDegreeId_whenDegreeIsNull() {
            entity.setDegree(null);

            assertThat(mapper.fromEntity(entity).getDegreeId()).isNull();
        }

        @Test
        void shouldReturnNullYears_whenTheyAreNull() {
            entity.setStartYear(null);
            entity.setEndYear(null);

            EmployeeEducationDto result = mapper.fromEntity(entity);

            assertThat(result.getStartYear()).isNull();
            assertThat(result.getEndYear()).isNull();
        }

        @Test
        void shouldReturnNull_whenEntityIsNull() {
            assertThat(mapper.fromEntity(null)).isNull();
        }
    }

    // =====================================================================
    // toEntity (если метод есть в TMapper)
    // =====================================================================

    @Nested
    class ToEntity {

        @Test
        void shouldMapBasicFields() {
            EmployeeEducationEntity result = mapper.toEntity(dto);

            assertThat(result.getStartYear()).isEqualTo(2015);
            assertThat(result.getEndYear()).isEqualTo(2019);
        }

        @Test
        void shouldResolveRelationsFromRepositories_viaAfterMapping() {
            EmployeeEducationEntity result = mapper.toEntity(dto);

            assertThat(result.getUniversity()).isSameAs(university);
            assertThat(result.getEducationType()).isSameAs(educationType);
            assertThat(result.getSpeciality()).isSameAs(specialty);
            assertThat(result.getDegree()).isSameAs(degree);

            verify(universityRepository).findById(UNIVERSITY_ID);
            verify(educationTypeRepository).findById(EDUCATION_TYPE_ID);
            verify(specialtyRepository).findById(SPECIALITY_ID);
            verify(degreeRepository).findById(DEGREE_ID);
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
        void shouldThrow_whenUniversityNotFound() {
            dto.setUniversityId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenEducationTypeNotFound() {
            dto.setEducationTypeId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenSpecialityNotFound() {
            dto.setSpecialityId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenDegreeNotFound() {
            dto.setDegreeId(999L);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenUniversityIdIsNull() {
            dto.setUniversityId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenEducationTypeIdIsNull() {
            dto.setEducationTypeId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenSpecialityIdIsNull() {
            dto.setSpecialityId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenDegreeIdIsNull() {
            dto.setDegreeId(null);

            assertThatThrownBy(() -> mapper.toEntity(dto))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldReturnNull_whenDtoIsNull() {
            assertThat(mapper.toEntity(null)).isNull();
        }
    }

    // =====================================================================
    // mergeToEntity (если метод есть в TMapper)
    // =====================================================================

    @Nested
    class MergeToEntity {

        @Test
        void shouldUpdateBasicFields() {
            EmployeeEducationEntity existing = createFullEntity();
            existing.setStartYear(2000);
            existing.setEndYear(2004);

            EmployeeEducationDto update = createFullDto();
            update.setStartYear(2015);
            update.setEndYear(2019);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getStartYear()).isEqualTo(2015);
            assertThat(existing.getEndYear()).isEqualTo(2019);
        }

        @Test
        void shouldNotChangeId() {
            EmployeeEducationEntity existing = createFullEntity();
            existing.setId(20L);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getId()).isEqualTo(20L);
        }

        @Test
        void shouldNotChangeEmployee() {
            EmployeeEntity originalEmployee = new EmployeeEntity();
            EmployeeEducationEntity existing = createFullEntity();
            existing.setEmployee(originalEmployee);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getEmployee()).isSameAs(originalEmployee);
        }

        @Test
        void shouldOverwriteRelationsFromRepositories_viaAfterMapping() {
            EducationUniversityEntity oldUniversity = new EducationUniversityEntity();
            oldUniversity.setId(777L);
            EmployeeEducationEntity existing = createFullEntity();
            existing.setUniversity(oldUniversity);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getUniversity()).isSameAs(university);
            assertThat(existing.getEducationType()).isSameAs(educationType);
            assertThat(existing.getSpeciality()).isSameAs(specialty);
            assertThat(existing.getDegree()).isSameAs(degree);
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeEducationEntity existing = createFullEntity();
            existing.setStartYear(2000);
            existing.setEndYear(2004);

            EmployeeEducationDto update = createFullDto();
            update.setStartYear(null);
            update.setEndYear(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getStartYear()).isNull();
            assertThat(existing.getEndYear()).isNull();
        }

        @Test
        void shouldThrow_whenUniversityNotFound() {
            EmployeeEducationDto update = createFullDto();
            update.setUniversityId(999L);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldThrow_whenAnyIdIsNull() {
            EmployeeEducationDto update = createFullDto();
            update.setUniversityId(null);

            assertThatThrownBy(() -> mapper.mergeToEntity(update, createFullEntity()))
                .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        void shouldReturnSameEntity_whenDtoIsNull() {
            EmployeeEducationEntity existing = createFullEntity();

            assertThat(mapper.mergeToEntity(null, existing)).isSameAs(existing);
        }
    }

    // =====================================================================
    // Фабричные методы
    // =====================================================================

    private EmployeeEducationEntity createFullEntity() {
        EmployeeEducationEntity e = new EmployeeEducationEntity();
        e.setId(10L);
        e.setUniversity(university);
        e.setEducationType(educationType);
        e.setSpeciality(specialty);
        e.setDegree(degree);
        e.setStartYear(2015);
        e.setEndYear(2019);
        return e;
    }

    private EmployeeEducationDto createFullDto() {
        EmployeeEducationDto d = new EmployeeEducationDto();
        d.setId(10L);
        d.setUniversityId(UNIVERSITY_ID);
        d.setEducationTypeId(EDUCATION_TYPE_ID);
        d.setSpecialityId(SPECIALITY_ID);
        d.setDegreeId(DEGREE_ID);
        d.setStartYear(2015);
        d.setEndYear(2019);
        return d;
    }
}