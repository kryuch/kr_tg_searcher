package ru.kryuch.krtg.searcher.service.employee;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.SettingService;
import ru.kryuch.krtg.searcher.type.setting.SettingCode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EmployeeResumeBuilderServiceTest {
    private final EmployeeResumeJsonParser parser = new EmployeeResumeJsonParser(new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));

    @Test
    void parsesEmployeeResumeAndPreservesNestedNames() throws Exception {
        DeepseekClient client = mock(DeepseekClient.class);
        SettingService settings = mock(SettingService.class);
        when(settings.getValueByCode(SettingCode.AI_RESUME_SCHEMA.getCode())).thenReturn("Формат резюме");
        when(settings.getValueByCode(SettingCode.AI_RESUME_PARSING.getCode())).thenReturn("Верни JSON");
        when(client.getCurrentGroupId()).thenReturn(11);
        when(client.execute(eq(11), contains("Формат резюме"))).thenReturn("READY");
        when(client.execute(11, "Иван, Java, Spring")).thenReturn("""
                {
                  "firstName": "Иван", "birthDate": "1995-03-18",
                  "city": "Казань", "languages": [{"language": "Английский", "level": "B2"}],
                  "contacts": [{"type": "EMAIL", "value": "test@example.org"}],
                  "profiles": [{
                    "developmentSpecialization": "Backend", "grades": ["Middle"],
                    "skills": ["Spring", "Java", "Spring"],
                    "projects": [{"organisation": "Пример", "role": "Разработчик", "skills": ["Java"]}]
                  }],
                  "educations": [{"university": "МГУ", "speciality": "Информатика"}]
                }
                """);

        EmployeeResumeDto resume = new EmployeeResumeBuilderService(client, parser, settings)
                .parseResume("Иван, Java, Spring");

        assertThat(resume.getFirstName()).isEqualTo("Иван");
        assertThat(resume.getCity()).isEqualTo("Казань");
        assertThat(resume.getLanguages().get(0).getLanguage()).isEqualTo("Английский");
        assertThat(resume.getContacts().get(0).getValue()).isEqualTo("test@example.org");
        assertThat(resume.getEducations().get(0).getSpeciality()).isEqualTo("Информатика");
        assertThat(resume.getProfiles().get(0).getSkills()).containsExactly("Spring", "Java");
        assertThat(resume.getProfiles().get(0).getProjects().get(0).getOrganisation()).isEqualTo("Пример");
        String json = parser.toJson(resume);
        assertThat(json).contains("1995-03-18").doesNotContain("person", "schemaVersion", "skillIds");
        assertThat(parser.parse(json)).usingRecursiveComparison().isEqualTo(resume);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "null", "{}", "{", "{\"person\":{\"firstName\":\"Иван\"}}",
            "{\"profiles\":[{\"skillIds\":[42]}]}"})
    void rejectsEmptyMalformedAndObsoleteResponses(String json) {
        assertThatThrownBy(() -> parser.parse(json)).isInstanceOf(IllegalStateException.class);
    }
}
