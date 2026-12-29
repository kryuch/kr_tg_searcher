package ru.kryuch.krtg.searcher.type;

import ru.kryuch.krtg.searcher.exception.UnsupportedFormatException;

import java.util.Locale;

public enum ResumeTemplate {
    KRRG("krrg", "resume/template"),
    SKILLSTAFF("skillstaff", "resume/skillstaff-template");

    private final String key;
    private final String template;

    ResumeTemplate(String key, String template) {
        this.key = key;
        this.template = template;
    }

    public static ResumeTemplate from(String value) {
        if (value == null || value.isBlank()) {
            return KRRG;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "krrg" -> KRRG;
            case "skillstaff" -> SKILLSTAFF;
            default -> throw new UnsupportedFormatException(value);
        };
    }

    public String key() {
        return key;
    }

    public String template() {
        return template;
    }
}
