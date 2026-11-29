package ru.kryuch.krtg.searcher.service.vacancy;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import ru.kryuch.krtg.searcher.dto.resume.ResumeDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
@Lazy
public class ResumeVacancyAdapterService {
    private final DeepseekClient client;
    private final EmployeeResumeJsonParser parser;

    private final ConcurrentMap<Integer, ResumeSession> sessions = new ConcurrentHashMap<>();

    private static final String READY = "READY";

    // Вынести в отдельные области
    private static final String SCHEMA_PROMPT = """
            Тебе нужно выделить релевантные навыки соискателя согласно требованиям вакансии/ Можно править формулировки и добавлять скиллы.
            Требования - максимальная релевантность и соответствие схеме.

            Возвращаемый объект содержит четыре поля:
            schemaVersion - целое число, версия схемы (обычно 1);
            person - объект с данными человека;
            education - массив записей об образовании;
            profiles - массив профилей (направлений) с навыками и проектами.

            Объект person содержит: lastName, firstName, middleName - строки (фамилия, имя, отчество);
            birthDate - дата рождения строкой в формате ГГГГ-ММ-ДД;
            gender - строка, строго одно из двух значений: MALE (мужчина) или FEMALE (женщина);
            citizenship - строка (гражданство).

            Массив education состоит из объектов: university - строка (вуз);
            specialty - строка (специальность); educationType - строка (тип образования, например высшее);
            startYear и endYear - целые числа (годы начала и окончания).

            Массив profiles состоит из объектов: direction - строка (направление, например Backend);
            grade - строка (грейд, например Junior, Middle, Senior);
            skills - массив навыков; projects - массив проектов.

            Каждый объект навыка в skills содержит: name - строка (название навыка);
            category - строка, строго одно из значений: LANGUAGE (язык программирования),
            FRAMEWORK (фреймворк), DATABASE (база данных), TOOL (инструмент),
            METHODOLOGY (методология), SOFT_SKILL (soft skill), OTHER (другое);
            level - целое число (уровень владения) или null.

            Каждый объект проекта в projects содержит: organization - строка (организация);
            position - строка (должность); startDate и endDate - даты строкой в формате ГГГГ-ММ-ДД;
            description - строка (описание); technologies - массив строк (использованные технологии).

            Правила заполнения: категории навыков и пол записывай только именами констант из списков выше,
            а не их русскими подписями; все даты только в формате ГГГГ-ММ-ДД; ничего не выдумывай -
            если данных нет, ставь null или опускай необязательное поле; если список пуст, оставляй пустой массив;
            числа записывай без кавычек, строки - в кавычках.
            
            Пример готового документа:
            {"schemaVersion":1,"person":{"lastName":"Иванов","firstName":"Иван","middleName":"Иванович",\
            "birthDate":"1995-04-12","gender":"MALE","citizenship":"РФ"},"education":[{"university":"МГУ",\
            "specialty":"Прикладная математика","educationType":"высшее","startYear":2013,"endYear":2017}],\
            "profiles":[{"direction":"Backend","grade":"Middle","skills":[{"name":"Java","category":"LANGUAGE",\
            "level":4},{"name":"Spring","category":"FRAMEWORK","level":3}],"projects":[{"organization":"ООО Ромашка",\
            "position":"Разработчик","startDate":"2020-01-10","endDate":"2022-06-30","description":"Разработка API",\
            "technologies":["Java","Spring","PostgreSQL"]}]}]}
            
            Как будешь готов к работе, напиши в чате "%s"
            """.formatted(READY);


    private String prepareTask(String resumeJson, String vacancyDetails) {
        return """
                Информация о вакансии:
                %s
                Информация о соискателе:
                %s
                Верни только JSON-документ по описанной выше схеме, без пояснений и блока Markdown.
                """.formatted(vacancyDetails, resumeJson);
    }

    public ResumeDto tailorToVacancy(ResumeDto resumeDto, VacancyDetailsDto detailsDto) {
        if (resumeDto == null || detailsDto == null) {
            throw new BusinessException("Для подгона резюме нужны и резюме, и вакансия");
        }

        Integer groupId = client.getCurrentGroupId();
        ResumeSession session = sessions.computeIfAbsent(groupId, id -> new ResumeSession());

        synchronized (session) {
            try {
                if (!session.prepared) {
                    prepareSession(groupId);
                    session.prepared = true;
                }

                String task = prepareTask(parser.toJson(resumeDto), detailsDto.toString());
                String response = client.execute(groupId, task);
                if (response == null || response.isBlank()) {
                    throw new BusinessException("DeepSeek вернул пустой ответ при подгоне резюме под вакансию");
                }
                return parser.parse(response);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException("Обработка резюме прервана", e);
            }
        }
    }

    public List<ResumeDto> tailorToVacancy(List<ResumeDto> resumeDtos, VacancyDetailsDto detailsDto) {
        if (resumeDtos == null) {
            throw new BusinessException("Список резюме не задан");
        }
        return resumeDtos.stream()
                .map(resume -> tailorToVacancy(resume, detailsDto))
                .toList();
    }

    private void prepareSession(Integer groupId) throws InterruptedException {
        String response = client.execute(groupId, SCHEMA_PROMPT);
        if (response == null || !READY.equalsIgnoreCase(response.strip())) {
            throw new BusinessException("DeepSeek не подтвердил готовность сессии " + groupId);
        }
    }

    private static class ResumeSession {
        private boolean prepared;
    }
}
