package ru.kryuch.krtg.searcher.service.employee;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import ru.kryuch.krtg.searcher.dto.resume.ResumeDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.helper.parser.EmployeeResumeJsonParser;
import ru.kryuch.krtg.searcher.integration.deepseek.DeepseekClient;
import ru.kryuch.krtg.searcher.service.SettingService;
import ru.kryuch.krtg.searcher.type.setting.SettingCode;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
@Lazy
public class EmployeeResumeBuilderService {
    private final DeepseekClient deepseekClient;
    private final EmployeeResumeJsonParser parser;
    private final SettingService settingsService;

    private final ConcurrentMap<Integer, ResumeSession> sessions = new ConcurrentHashMap<>();

    private final static String READY = "READY";

    private String prepareMessage() {
        String schemaPrompt = requirePrompt(SettingCode.AI_RESUME_SCHEMA);
        String parsingPrompt = requirePrompt(SettingCode.AI_RESUME_PARSING);

        return """
                Инструкция: %s
                Схема: %s
                Когда будешь готов, ответь только %s.
                """.formatted(parsingPrompt, schemaPrompt, READY);
    }

    private String requirePrompt(SettingCode settingCode) {
        String code = settingCode.getCode();
        String prompt;
        try {
            prompt = settingsService.getValueByCode(code);
        } catch (IndexOutOfBoundsException e) {
            throw new BusinessException("Не найдено значение настройки " + code, e);
        }
        return Optional.ofNullable(prompt)
                .filter(value -> !value.isBlank())
                .orElseThrow(() -> new BusinessException("Не найдено значение настройки " + code));
    }

    private void prepareSession(Integer groupId) throws InterruptedException {
        String response = deepseekClient.execute(groupId, prepareMessage());
        if (response == null || !READY.equalsIgnoreCase(response.strip())) {
            throw new BusinessException("DeepSeek не подтвердил готовность сессии " + groupId);
        }
    }

    public ResumeDto serializeToResumeDto(String input) {
        Integer groupId = deepseekClient.getCurrentGroupId();
        ResumeSession session = sessions.computeIfAbsent(groupId, id -> new ResumeSession());

        synchronized (session) {
            try {
                if (!session.prepared) {
                    prepareSession(groupId);
                    session.prepared = true;
                }
                return parser.parse(deepseekClient.execute(groupId, input));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException("Обработка резюме прервана", e);
            }
        }
    }

    private static class ResumeSession {
        private boolean prepared;
    }
}
