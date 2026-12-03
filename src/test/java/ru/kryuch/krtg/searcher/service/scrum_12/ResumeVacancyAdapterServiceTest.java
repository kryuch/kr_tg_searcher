package ru.kryuch.krtg.searcher.service.scrum_12;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kryuch.krtg.searcher.dto.resume.ResumeDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.SettingService;
import ru.kryuch.krtg.searcher.service.vacancy.ResumeVacancyAdapterService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.kryuch.krtg.searcher.type.setting.SettingCode.AI_RESUME_SCHEMA;
import static ru.kryuch.krtg.searcher.type.setting.SettingCode.AI_RESUME_TAILOR;

@ExtendWith(MockitoExtension.class)
class ResumeVacancyAdapterServiceTest {
    private static final String TAILOR_PROMPT = "Учитывай требования вакансии.";
    private static final String SCHEMA_PROMPT = "Объект содержит поля person и profiles.";
    private static final String TAILORED_JSON = """
            {
              "schemaVersion": 1,
              "person": {"lastName": "Петров", "firstName": "Пётр", "gender": "MALE"},
              "profiles": []
            }
            """;

    @Mock
    private DeepseekClient client;

    @Mock
    private SettingService settingService;

    private ResumeVacancyAdapterService adapter;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        adapter = new ResumeVacancyAdapterService(client, new EmployeeResumeJsonParser(objectMapper), settingService);
        when(client.getCurrentGroupId()).thenReturn(7);
    }

    @Test
    void sendsOneCompletePromptForEachResume() throws Exception {
        stubPrompts();
        when(client.execute(eq(7), anyString())).thenReturn(TAILORED_JSON);

        VacancyDetailsDto vacancy = vacancy();

        assertEquals("Петров", adapter.tailorToVacancy(resume("Иванов"), vacancy).getPerson().getLastName());
        assertEquals("Петров", adapter.tailorToVacancy(resume("Сидоров"), vacancy).getPerson().getLastName());

        ArgumentCaptor<String> prompts = ArgumentCaptor.forClass(String.class);
        verify(client, times(2)).execute(eq(7), prompts.capture());

        for (String message : prompts.getAllValues()) {
            assertTrue(message.contains("Инструкция: " + TAILOR_PROMPT));
            assertTrue(message.contains("Схема: " + SCHEMA_PROMPT));
            assertTrue(message.contains("Информация о вакансии: " + vacancy));
            assertTrue(message.contains("Информация о соискателе: {"));
            assertTrue(message.contains("Верни только JSON-документ"));
        }
        assertTrue(prompts.getAllValues().get(0).contains("\"lastName\":\"Иванов\""));
        assertTrue(prompts.getAllValues().get(1).contains("\"lastName\":\"Сидоров\""));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t ")
    void rejectsMissingOrBlankSchema(String schemaPrompt) throws Exception {
        String code = AI_RESUME_SCHEMA.getCode();
        when(settingService.getValueByCode(AI_RESUME_TAILOR.getCode())).thenReturn(TAILOR_PROMPT);
        when(settingService.getValueByCode(code)).thenReturn(schemaPrompt);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adapter.tailorToVacancy(resume("Иванов"), vacancy()));
        assertTrue(exception.getMessage().contains(code));
        verify(client, never()).execute(anyInt(), anyString());
    }

    @Test
    void rejectsMissingAdministrativeSettingValue() throws Exception {
        String code = AI_RESUME_TAILOR.getCode();
        when(settingService.getValueByCode(code)).thenThrow(new IndexOutOfBoundsException());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adapter.tailorToVacancy(resume("Иванов"), vacancy()));
        assertTrue(exception.getMessage().contains(code));
        verify(client, never()).execute(anyInt(), anyString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsEmptyDeepSeekResult(String response) throws Exception {
        stubPrompts();
        when(client.execute(eq(7), anyString())).thenReturn(response);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adapter.tailorToVacancy(resume("Иванов"), vacancy()));
        assertTrue(exception.getMessage().contains("DeepSeek вернул пустой ответ"));
        verify(client).execute(eq(7), anyString());
    }

    private void stubPrompts() {
        when(settingService.getValueByCode(AI_RESUME_TAILOR.getCode())).thenReturn(TAILOR_PROMPT);
        when(settingService.getValueByCode(AI_RESUME_SCHEMA.getCode())).thenReturn(SCHEMA_PROMPT);
    }

    private ResumeDto resume(String lastName) {
        ResumeDto.Person person = new ResumeDto.Person();
        person.setLastName(lastName);
        person.setFirstName("Иван");
        ResumeDto resume = new ResumeDto();
        resume.setSchemaVersion(1);
        resume.setPerson(person);
        return resume;
    }

    private VacancyDetailsDto vacancy() {
        VacancyDetailsDto vacancy = new VacancyDetailsDto();
        vacancy.setTitle("Java-разработчик");
        vacancy.setOrganisation("Ромашка");
        vacancy.setRequirements("Spring Boot, PostgreSQL");
        return vacancy;
    }
}
