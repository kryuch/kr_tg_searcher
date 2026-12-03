package ru.kryuch.krtg.searcher.helper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kryuch.krtg.searcher.dto.EmployeeDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeLanguageDto;
import ru.kryuch.krtg.searcher.entity.EmployeeEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeContactEntity;
import ru.kryuch.krtg.searcher.entity.employee.EmployeeLanguageEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationCityEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationLanguageEntity;
import ru.kryuch.krtg.searcher.entity.location.LocationStateEntity;
import ru.kryuch.krtg.searcher.mapper.EmployeeMapper;
import ru.kryuch.krtg.searcher.repository.location.LocationCityRepository;
import ru.kryuch.krtg.searcher.repository.location.LocationLanguageRepository;
import ru.kryuch.krtg.searcher.repository.location.LocationStateRepository;
import ru.kryuch.krtg.searcher.type.ContactType;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeHelperTest {

    @Mock
    private EmployeeMapper employeeMapper;

    @Mock
    private LocationStateRepository locationStateRepository;

    @Mock
    private LocationCityRepository locationCityRepository;

    @Mock
    private LocationLanguageRepository locationLanguageRepository;

    @InjectMocks
    private EmployeeHelper employeeHelper;

    @Test
    void dtoToEntity_shouldMapAllFields() {
        // given
        EmployeeDto dto = EmployeeDto.builder()
            .lastName("Иванов")
            .firstName("Иван")
            .middleName("Иванович")
            .birthDate(LocalDate.of(1990, 1, 1))
            .isMale(true)
            .citizenshipId(7L)
            .cityId(68L)
            .contacts(List.of(new EmployeeContactDto("+7 999 123-45-67", ContactType.PHONE)))
            .languages(List.of(createLanguage(100L, "C2")))
            .build();

        LocationStateEntity state = new LocationStateEntity();
        state.setId(7L);
        state.setCode("RU");
        state.setName("Россия");

        LocationCityEntity city = new LocationCityEntity();
        city.setId(68L);
        city.setName("Москва");
        city.setState(state);

        LocationLanguageEntity language = new LocationLanguageEntity();
        language.setId(100L);
        language.setName("русский");

        EmployeeEntity mappedEntity = new EmployeeEntity();
        mappedEntity.setLastName("Иванов");
        mappedEntity.setFirstName("Иван");
        mappedEntity.setMiddleName("Иванович");
        mappedEntity.setBirthDate(LocalDate.of(1990, 1, 1));
        mappedEntity.setIsMale(true);

        when(employeeMapper.toEntity(dto)).thenReturn(mappedEntity);
        when(locationStateRepository.findById(state.getId())).thenReturn(Optional.of(state));
        when(locationCityRepository.findById(city.getId())).thenReturn(Optional.of(city));
        when(locationLanguageRepository.findById(language.getId())).thenReturn(Optional.of(language));

        // when
        EmployeeEntity result = employeeHelper.dtoToEntity(dto);

        // then
        assertThat(result.getCitizenship()).isEqualTo(state);
        assertThat(result.getCity()).isEqualTo(city);
        assertThat(result.getContacts()).hasSize(1);
        EmployeeContactEntity contact = result.getContacts().iterator().next();
        assertThat(contact.getEmployee()).isEqualTo(result);
        assertThat(contact.getType()).isEqualTo(ContactType.PHONE.name());
        assertThat(contact.getValue()).isEqualTo("+7 999 123-45-67");
        assertThat(result.getLanguages()).hasSize(1);
        EmployeeLanguageEntity lang = result.getLanguages().iterator().next();
        assertThat(lang.getEmployee()).isEqualTo(result);
        assertThat(lang.getLanguage()).isEqualTo(language);
        assertThat(lang.getLevel()).isEqualTo("C2");
    }

    @Test
    void dtoToEntity_shouldRejectMissingCitizenship() {
        // given
        EmployeeDto dto = EmployeeDto.builder()
            .lastName("Иванов")
            .firstName("Иван")
            .middleName("Иванович")
            .birthDate(LocalDate.of(1990, 1, 1))
            .isMale(true)
            .citizenshipId(7L)
            .cityId(68L)
            .contacts(List.of())
            .languages(List.of())
            .build();

        EmployeeEntity mappedEntity = new EmployeeEntity();
        when(employeeMapper.toEntity(dto)).thenReturn(mappedEntity);
        when(locationStateRepository.findById(dto.getCitizenshipId())).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> employeeHelper.dtoToEntity(dto))
            .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void dtoToEntity_shouldHandleMissingLanguage() {
        // given
        long missingLanguageId = 999L;
        EmployeeDto dto = EmployeeDto.builder()
            .lastName("Иванов")
            .firstName("Иван")
            .middleName("Иванович")
            .birthDate(LocalDate.of(1990, 1, 1))
            .isMale(true)
            .citizenshipId(7L)
            .cityId(68L)
            .contacts(List.of())
            .languages(List.of(createLanguage(missingLanguageId, "A1")))
            .build();

        LocationStateEntity state = new LocationStateEntity();
        state.setId(7L);
        LocationCityEntity city = new LocationCityEntity();
        city.setId(68L);

        EmployeeEntity mappedEntity = new EmployeeEntity();
        when(employeeMapper.toEntity(dto)).thenReturn(mappedEntity);
        when(locationStateRepository.findById(state.getId())).thenReturn(Optional.of(state));
        when(locationCityRepository.findById(city.getId())).thenReturn(Optional.of(city));
        when(locationLanguageRepository.findById(missingLanguageId)).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> employeeHelper.dtoToEntity(dto))
            .isInstanceOf(NoSuchElementException.class);
        verify(locationLanguageRepository).findById(missingLanguageId);
    }

    private EmployeeLanguageDto createLanguage(long languageId, String level) {
        EmployeeLanguageDto lang = new EmployeeLanguageDto();
        lang.setLanguageId(languageId);
        lang.setLevel(level);
        return lang;
    }
}
