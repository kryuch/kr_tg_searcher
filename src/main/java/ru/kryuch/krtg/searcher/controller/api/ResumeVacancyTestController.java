package ru.kryuch.krtg.searcher.controller.api;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.vacancy.ResumeVacancyAdapterService;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Временный контроллер для проверки {@link ResumeVacancyAdapterService} на тестовых данных.
 */
@RestController
@RequestMapping("/api/test/resume-vacancy")
@RequiredArgsConstructor
public class ResumeVacancyTestController {

    private final ResumeVacancyAdapterService adapter;
    private final DeepseekClient client;
    private final EmployeeResumeJsonParser parser;

    /** Что именно уйдёт в DeepSeek: id сессии, JSON резюме и строка вакансии. */
    @GetMapping("/info")
    public TestData info() {
        return new TestData(
                client.getCurrentGroupId(),
                parser.toJson(resume()),
                vacancy().toString()
        );
    }

    /** Полный прогон на встроенных тестовых данных. */
    @PostMapping("/tailor")
    public EmployeeResumeDto tailor() {
        return adapter.tailorToVacancy(resume(), vacancy());
    }

    /** Полный прогон на произвольных DTO, переданных в теле запроса. */
    @PostMapping("/tailor/custom")
    public EmployeeResumeDto tailor(@RequestBody TailorRequest request) {
        return adapter.tailorToVacancy(request.resume(), request.vacancy());
    }

    private EmployeeResumeDto resume() {
        EmployeeResumeProfileDto profile = new EmployeeResumeProfileDto();
        profile.setName("Java-разработчик");
        profile.setDevelopmentSpecialization("Backend");
        profile.setGrades(Set.of("Middle"));
        profile.setSkills(Set.of("Java", "Spring Boot", "PostgreSQL"));
        profile.setProjects(List.of());

        EmployeeResumeDto resume = new EmployeeResumeDto();
        resume.setLastName("Иванов");
        resume.setFirstName("Алексей");
        resume.setMiddleName("Сергеевич");
        resume.setBirthDate(LocalDate.of(1995, 3, 18));
        resume.setGender("Мужской");
        resume.setCitizenship("Россия");
        resume.setEducations(List.of());
        resume.setProfiles(List.of(profile));
        return resume;
    }

    private VacancyDetailsDto vacancy() {
        VacancyDetailsDto vacancy = new VacancyDetailsDto();
        vacancy.setTitle("Java-разработчик");
        vacancy.setOrganisation("Ромашка");
        vacancy.setGrades(List.of("Middle"));
        vacancy.setRequirements("Java, Spring Boot, PostgreSQL, Docker");
        vacancy.setDescription("Разработка backend-сервисов");
        vacancy.setAdditionalRequirements("Опыт работы с REST API");
        return vacancy;
    }

    public record TestData(Integer groupId, String resumeJson, String vacancyText) {
    }

    public record TailorRequest(EmployeeResumeDto resume, VacancyDetailsDto vacancy) {
    }
}
