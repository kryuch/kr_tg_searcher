package ru.kryuch.krtg.searcher.helper.parser;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;

@Component
@RequiredArgsConstructor
public class EmployeeResumeJsonParser {
    private final ObjectMapper objectMapper;

    public String toJson(EmployeeResumeDto resume) {
        try {
            return objectMapper.writeValueAsString(resume);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось сериализовать резюме", e);
        }
    }

    public EmployeeResumeDto parse(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalStateException("Получен пустой ответ");
        }

        try {
            EmployeeResumeDto resume = objectMapper.readerFor(EmployeeResumeDto.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(json);
            if (resume == null || resume.equals(new EmployeeResumeDto())) {
                throw new IllegalStateException("В JSON отсутствуют данные резюме");
            }
            return resume;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось разобрать JSON резюме", e);
        }
    }
}