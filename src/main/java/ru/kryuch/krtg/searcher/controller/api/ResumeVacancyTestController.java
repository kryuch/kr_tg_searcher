package ru.kryuch.krtg.searcher.controller.api;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.kryuch.krtg.searcher.dto.resume.ResumeDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.vacancy.ResumeVacancyAdapterService;

import java.time.LocalDate;
import java.util.List;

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
    public ResumeDto tailor() {
        return adapter.tailorToVacancy(resume(), vacancy());
    }

    /** Полный прогон на произвольных DTO, переданных в теле запроса. */
    @PostMapping("/tailor/custom")
    public ResumeDto tailor(@RequestBody TailorRequest request) {
        return adapter.tailorToVacancy(request.resume(), request.vacancy());
    }

    private ResumeDto resume() {
        ResumeDto.Person person = new ResumeDto.Person();
        person.setLastName("Иванов");
        person.setFirstName("Алексей");
        person.setMiddleName("Сергеевич");
        person.setBirthDate(LocalDate.of(1995, 3, 18));
        person.setGender(ResumeDto.Gender.MALE);
        person.setCitizenship("Россия");

        ResumeDto.Skill java = new ResumeDto.Skill();
        java.setName("Java");
        java.setCategory(ResumeDto.SkillCategory.LANGUAGE);
        java.setLevel(5);

        ResumeDto.Skill spring = new ResumeDto.Skill();
        spring.setName("Spring Boot");
        spring.setCategory(ResumeDto.SkillCategory.FRAMEWORK);
        spring.setLevel(4);

        ResumeDto.Skill postgres = new ResumeDto.Skill();
        postgres.setName("PostgreSQL");
        postgres.setCategory(ResumeDto.SkillCategory.DATABASE);
        postgres.setLevel(3);

        ResumeDto.Profile profile = new ResumeDto.Profile();
        profile.setDirection("Backend");
        profile.setGrade("Middle");
        profile.setSkills(List.of(java, spring, postgres));
        profile.setProjects(List.of());

        ResumeDto resume = new ResumeDto();
        resume.setSchemaVersion(1);
        resume.setPerson(person);
        resume.setEducation(List.of());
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

    public record TailorRequest(ResumeDto resume, VacancyDetailsDto vacancy) {
    }
}
