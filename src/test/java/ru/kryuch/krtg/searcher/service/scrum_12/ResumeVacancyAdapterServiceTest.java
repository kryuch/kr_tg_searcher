package ru.kryuch.krtg.searcher.service.scrum_12;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kryuch.krtg.searcher.dto.resume.ResumeDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.vacancy.ResumeVacancyAdapterService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumeVacancyAdapterServiceTest {
    private static final String TAILORED_JSON = """
            {
              "schemaVersion": 1,
              "person": {"lastName": "Петров", "firstName": "Пётр", "gender": "MALE"},
              "profiles": []
            }
            """;

    @Mock
    private DeepseekClient client;

    private ResumeVacancyAdapterService adapter;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        adapter = new ResumeVacancyAdapterService(client, new EmployeeResumeJsonParser(objectMapper));
    }

    @Test
    void preparesSessionOnceAndSendsBothResumesAndVacancy() throws Exception {
        when(client.getCurrentGroupId()).thenReturn(7);
        when(client.execute(eq(7), anyString())).thenReturn("READY", TAILORED_JSON);

        ResumeDto resume = resume("Иванов");
        VacancyDetailsDto vacancy = vacancy();

        assertEquals("Петров", adapter.tailorToVacancy(resume, vacancy).getPerson().getLastName());
        assertEquals("Петров", adapter.tailorToVacancy(resume, vacancy).getPerson().getLastName());

        ArgumentCaptor<String> prompts = ArgumentCaptor.forClass(String.class);
        verify(client, times(3)).execute(eq(7), prompts.capture());

        String schemaPrompt = prompts.getAllValues().get(0);
        assertTrue(schemaPrompt.contains("READY"));
        assertTrue(schemaPrompt.contains("category"));

        String taskPrompt = prompts.getAllValues().get(1);
        assertTrue(taskPrompt.contains("Java-разработчик"));
        assertTrue(taskPrompt.contains("Spring Boot"));
        assertTrue(taskPrompt.contains(vacancy.toString()));
        assertTrue(taskPrompt.contains("\"lastName\":\"Иванов\""));
        assertFalse(taskPrompt.contains("READY"));
    }

    @Test
    void failsWhenDeepSeekDoesNotConfirmReadiness() throws Exception {
        when(client.getCurrentGroupId()).thenReturn(7);
        when(client.execute(anyInt(), anyString())).thenReturn("не готов");

        assertThrows(BusinessException.class, () -> adapter.tailorToVacancy(resume("Иванов"), vacancy()));
        verify(client, times(1)).execute(eq(7), anyString());
    }

    @Test
    void failsWhenDeepSeekReturnsEmptyResult() throws Exception {
        when(client.getCurrentGroupId()).thenReturn(7);
        when(client.execute(anyInt(), anyString())).thenReturn("READY", "   ");

        assertThrows(BusinessException.class, () -> adapter.tailorToVacancy(resume("Иванов"), vacancy()));
        verify(client, times(2)).execute(eq(7), anyString());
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
