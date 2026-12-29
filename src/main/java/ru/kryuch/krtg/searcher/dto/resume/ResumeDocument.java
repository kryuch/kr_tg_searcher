package ru.kryuch.krtg.searcher.dto.resume;

import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.type.ResumeTemplate;
import ru.kryuch.krtg.searcher.util.generator.RenderableDocument;

import java.util.Map;

public record ResumeDocument(ResumeViewModel view, ResumeTemplate format) implements RenderableDocument {

    public static ResumeDocument from(EmployeeResumeDto resume) {
        return from(resume, ResumeTemplate.KRRG);
    }

    public static ResumeDocument from(EmployeeResumeDto resume, ResumeTemplate format) {
        ResumeTemplate resolvedFormat = format == null ? ResumeTemplate.KRRG : format;
        ResumeViewModel view = switch (resolvedFormat) {
            case KRRG -> ResumeView.from(resume);
            case SKILLSTAFF -> SkillStaffResumeView.from(resume);
        };
        return new ResumeDocument(view, resolvedFormat);
    }

    @Override
    public String template() {
        return format.template();
    }

    @Override
    public Map<String, Object> model() {
        return Map.of("view", view);
    }
}
