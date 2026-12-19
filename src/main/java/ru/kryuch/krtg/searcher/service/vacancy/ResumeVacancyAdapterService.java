package ru.kryuch.krtg.searcher.service.vacancy;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancyDetailsDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.SettingService;
import ru.kryuch.krtg.searcher.type.setting.SettingCode;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
@Lazy
public class ResumeVacancyAdapterService {
    private final DeepseekClient client;
    private final EmployeeResumeJsonParser parser;
    private final SettingService settingService;

    private final ConcurrentMap<Integer, Object> groupLocks = new ConcurrentHashMap<>();

    private String prepareMessage(String resumeJson, String vacancyDetails) {
        String tailorPrompt = requirePrompt(SettingCode.AI_RESUME_TAILOR);
        String schemaPrompt = requirePrompt(SettingCode.AI_RESUME_SCHEMA);

        return """
                Инструкция: %s
                Схема: %s
                Информация о вакансии: %s
                Информация о соискателе: %s
                Верни только JSON-документ по описанной выше схеме, без пояснений и блока Markdown.
                """.formatted(tailorPrompt, schemaPrompt, vacancyDetails, resumeJson);
    }

    private String requirePrompt(SettingCode settingCode) {
        String code = settingCode.getCode();
        String prompt;
        try {
            prompt = settingService.getValueByCode(code);
        } catch (IndexOutOfBoundsException e) {
            throw new BusinessException("Не найдено значение настройки " + code, e);
        }
        return Optional.ofNullable(prompt)
                .filter(value -> !value.isBlank())
                .orElseThrow(() -> new BusinessException("Не найдено значение настройки " + code));
    }

    public EmployeeResumeDto tailorToVacancy(EmployeeResumeDto resumeDto, VacancyDetailsDto detailsDto) {
        if (resumeDto == null || detailsDto == null) {
            throw new BusinessException("Для подгона резюме нужны и резюме, и вакансия");
        }

        Integer groupId = client.getCurrentGroupId();
        Object groupLock = groupLocks.computeIfAbsent(groupId, id -> new Object());

        synchronized (groupLock) {
            try {
                String message = prepareMessage(parser.toJson(resumeDto), detailsDto.toString());
                String response = client.execute(groupId, message);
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

    public List<EmployeeResumeDto> tailorToVacancy(List<EmployeeResumeDto> resumeDtos, VacancyDetailsDto detailsDto) {
        if (resumeDtos == null) {
            throw new BusinessException("Список резюме не задан");
        }
        return resumeDtos.stream()
                .map(resume -> tailorToVacancy(resume, detailsDto))
                .toList();
    }
}
