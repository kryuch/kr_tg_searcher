package ru.kryuch.krtg.searcher.mapper.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationDegreeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationSpecialtyEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationTypeEntity;
import ru.kryuch.krtg.searcher.entity.education.EducationUniversityEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeEducationEntity;

import static org.assertj.core.api.Assertions.assertThat;

class EmployeeResumeEducationMapperTest {

    // ---- константы фикстур ----
    private static final String UNIVERSITY_NAME = "Harvard University";
    private static final String EDUCATION_TYPE_NAME = "Bachelor";
    private static final String DEGREE_NAME = "Bachelor of Science";
    private static final String SPECIALITY_NAME = "Computer Science";

    // ---- SUT ----
    private EmployeeResumeEducationMapper mapper;

    // ---- общие фикстуры (создаются один раз в @BeforeEach) ----
    private EducationUniversityEntity university;
    private EducationTypeEntity educationType;
    private EducationDegreeEntity degree;
    private EducationSpecialtyEntity speciality;

    private EmployeeEducationEntity entity;
    private EmployeeResumeEducationDto dto;

    @BeforeEach
    void setUp() {
        university = new EducationUniversityEntity();
        university.setId(1L);
        university.setName(UNIVERSITY_NAME);

        educationType = new EducationTypeEntity();
        educationType.setId(2L);
        educationType.setName(EDUCATION_TYPE_NAME);

        degree = new EducationDegreeEntity();
        degree.setId(3L);
        degree.setName(DEGREE_NAME);

        speciality = new EducationSpecialtyEntity();
        speciality.setId(4L);
        speciality.setName(SPECIALITY_NAME);

        mapper = Mappers.getMapper(EmployeeResumeEducationMapper.class);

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
            EmployeeResumeEducationDto result = mapper.fromEntity(entity);

            assertThat(result.getStartYear()).isEqualTo(2015);
            assertThat(result.getEndYear()).isEqualTo(2019);
            assertThat(result.getUniversity()).isEqualTo(UNIVERSITY_NAME);
            assertThat(result.getEducationType()).isEqualTo(EDUCATION_TYPE_NAME);
            assertThat(result.getDegree()).isEqualTo(DEGREE_NAME);
            assertThat(result.getSpeciality()).isEqualTo(SPECIALITY_NAME);
        }

        @Test
        void shouldReturnNullUniversity_whenUniversityIsNull() {
            entity.setUniversity(null);

            assertThat(mapper.fromEntity(entity).getUniversity()).isNull();
        }

        @Test
        void shouldReturnNullEducationType_whenEducationTypeIsNull() {
            entity.setEducationType(null);

            assertThat(mapper.fromEntity(entity).getEducationType()).isNull();
        }

        @Test
        void shouldReturnNullDegree_whenDegreeIsNull() {
            entity.setDegree(null);

            assertThat(mapper.fromEntity(entity).getDegree()).isNull();
        }

        @Test
        void shouldReturnNullSpeciality_whenSpecialityIsNull() {
            entity.setSpeciality(null);

            assertThat(mapper.fromEntity(entity).getSpeciality()).isNull();
        }

        @Test
        void shouldReturnNullYears_whenTheyAreNull() {
            entity.setStartYear(null);
            entity.setEndYear(null);

            EmployeeResumeEducationDto result = mapper.fromEntity(entity);

            assertThat(result.getStartYear()).isNull();
            assertThat(result.getEndYear()).isNull();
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
            EmployeeEducationEntity result = mapper.toEntity(dto);

            assertThat(result.getStartYear()).isEqualTo(2015);
            assertThat(result.getEndYear()).isEqualTo(2019);
        }

        @Test
        void shouldIgnoreUniversity() {
            assertThat(mapper.toEntity(dto).getUniversity()).isNull();
        }

        @Test
        void shouldIgnoreEducationType() {
            assertThat(mapper.toEntity(dto).getEducationType()).isNull();
        }

        @Test
        void shouldIgnoreDegree() {
            assertThat(mapper.toEntity(dto).getDegree()).isNull();
        }

        @Test
        void shouldIgnoreSpeciality() {
            assertThat(mapper.toEntity(dto).getSpeciality()).isNull();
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
        void shouldMapNullFieldsAsNull() {
            EmployeeResumeEducationDto empty = new EmployeeResumeEducationDto();

            EmployeeEducationEntity result = mapper.toEntity(empty);

            assertThat(result.getStartYear()).isNull();
            assertThat(result.getEndYear()).isNull();
            assertThat(result.getUniversity()).isNull();
            assertThat(result.getEducationType()).isNull();
            assertThat(result.getDegree()).isNull();
            assertThat(result.getSpeciality()).isNull();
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
            EmployeeEducationEntity existing = createFullEntity();
            existing.setStartYear(2000);
            existing.setEndYear(2004);

            EmployeeResumeEducationDto update = createFullDto();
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
        void shouldNotChangeUniversity() {
            EducationUniversityEntity originalUniversity = new EducationUniversityEntity();
            originalUniversity.setId(777L);
            originalUniversity.setName("Другой университет");

            EmployeeEducationEntity existing = createFullEntity();
            existing.setUniversity(originalUniversity);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getUniversity()).isSameAs(originalUniversity);
        }

        @Test
        void shouldNotChangeEducationType() {
            EducationTypeEntity originalEducationType = new EducationTypeEntity();
            originalEducationType.setId(777L);
            originalEducationType.setName("Другой тип");

            EmployeeEducationEntity existing = createFullEntity();
            existing.setEducationType(originalEducationType);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getEducationType()).isSameAs(originalEducationType);
        }

        @Test
        void shouldNotChangeDegree() {
            EducationDegreeEntity originalDegree = new EducationDegreeEntity();
            originalDegree.setId(777L);
            originalDegree.setName("Другая степень");

            EmployeeEducationEntity existing = createFullEntity();
            existing.setDegree(originalDegree);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getDegree()).isSameAs(originalDegree);
        }

        @Test
        void shouldNotChangeSpeciality() {
            EducationSpecialtyEntity originalSpeciality = new EducationSpecialtyEntity();
            originalSpeciality.setId(777L);
            originalSpeciality.setName("Другая специальность");

            EmployeeEducationEntity existing = createFullEntity();
            existing.setSpeciality(originalSpeciality);

            mapper.mergeToEntity(dto, existing);

            assertThat(existing.getSpeciality()).isSameAs(originalSpeciality);
        }

        @Test
        void shouldOverwriteFieldsWithNull_whenDtoFieldsAreNull() {
            EmployeeEducationEntity existing = createFullEntity();
            existing.setStartYear(2000);
            existing.setEndYear(2004);

            EmployeeResumeEducationDto update = createFullDto();
            update.setStartYear(null);
            update.setEndYear(null);

            mapper.mergeToEntity(update, existing);

            assertThat(existing.getStartYear()).isNull();
            assertThat(existing.getEndYear()).isNull();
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
        e.setDegree(degree);
        e.setSpeciality(speciality);
        e.setStartYear(2015);
        e.setEndYear(2019);
        return e;
    }

    private EmployeeResumeEducationDto createFullDto() {
        EmployeeResumeEducationDto d = new EmployeeResumeEducationDto();
        d.setStartYear(2015);
        d.setEndYear(2019);
        d.setUniversity(UNIVERSITY_NAME);
        d.setEducationType(EDUCATION_TYPE_NAME);
        d.setDegree(DEGREE_NAME);
        d.setSpeciality(SPECIALITY_NAME);
        return d;
    }
}