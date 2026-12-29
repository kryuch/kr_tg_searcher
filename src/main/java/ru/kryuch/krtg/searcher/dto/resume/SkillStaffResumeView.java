package ru.kryuch.krtg.searcher.dto.resume;

import ru.kryuch.krtg.searcher.dto.employee.EmployeeContactDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.type.ContactType;
import ru.kryuch.krtg.searcher.util.ProjectOrder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record SkillStaffResumeView(
        String fullName,
        List<FieldView> fields,
        List<String> skills,
        List<ProjectView> projects,
        List<EducationView> education,
        List<LanguageView> languages
) implements ResumeViewModel {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter MONTH_YEAR_FORMAT =
            DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("ru"));

    private static final String FALLBACK_TITLE = "Резюме";
    private static final String FALLBACK_EDUCATION = "Учебное заведение";
    private static final String FALLBACK_PROJECT = "Проект";
    private static final String UNKNOWN_START = "…";
    private static final String PRESENT = "по наст. время";

    public static SkillStaffResumeView from(EmployeeResumeDto resume) {
        if (resume == null) {
            return new SkillStaffResumeView(FALLBACK_TITLE, List.of(), List.of(), List.of(), List.of(), List.of());
        }

        List<EmployeeResumeProfileDto> profiles = mapList(resume.getProfiles(), Function.identity());

        List<FieldView> fields = new ArrayList<>();
        addField(fields, "Специализация", specialization(profiles));
        addField(fields, "Грейд", grades(profiles));
        addField(fields, "Дата рождения", formatDate(resume.getBirthDate()));
        addField(fields, "Пол", trimToNull(resume.getGender()));
        addField(fields, "Город", joinNonBlank(", ", resume.getState(), resume.getCity()));
        addField(fields, "Гражданство", trimToNull(resume.getCitizenship()));
        addField(fields, "Телефон", phones(resume.getContacts()));

        String name = joinNonBlank(" ", resume.getLastName(), resume.getFirstName(), resume.getMiddleName());

        List<ProjectView> projects = profiles.stream()
                .flatMap(profile -> mapList(profile.getProjects(), Function.identity()).stream())
                .sorted(new ProjectOrder())
                .map(SkillStaffResumeView::toProjectView)
                .toList();

        return new SkillStaffResumeView(
                defaultIfBlank(name, FALLBACK_TITLE),
                List.copyOf(fields),
                skills(profiles),
                projects,
                mapList(resume.getEducations(), SkillStaffResumeView::toEducationView),
                mapList(resume.getLanguages(), SkillStaffResumeView::toLanguageView)
        );
    }

    private static String specialization(List<EmployeeResumeProfileDto> profiles) {
        List<String> values = profiles.stream()
                .map(profile -> defaultIfBlank(profile.getDevelopmentSpecialization(), profile.getName()))
                .map(SkillStaffResumeView::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return joinNonBlank(", ", values);
    }

    private static String grades(List<EmployeeResumeProfileDto> profiles) {
        List<String> values = profiles.stream()
                .flatMap(profile -> mapList(profile.getGrades(), Function.identity()).stream())
                .map(SkillStaffResumeView::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return joinNonBlank(", ", values);
    }

    private static String phones(List<EmployeeContactDto> contacts) {
        List<String> values = mapList(contacts, Function.identity()).stream()
                .filter(contact -> contact.getType() == ContactType.PHONE)
                .map(EmployeeContactDto::getValue)
                .map(SkillStaffResumeView::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return joinNonBlank(", ", values);
    }

    private static List<String> skills(List<EmployeeResumeProfileDto> profiles) {
        return profiles.stream()
                .flatMap(profile -> mapList(profile.getSkills(), Function.identity()).stream())
                .map(SkillStaffResumeView::trimToNull)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static ProjectView toProjectView(EmployeeResumeProfileProjectDto project) {
        String title = defaultIfBlank(joinNonBlank(" — ", project.getName(), project.getOrganisation()), FALLBACK_PROJECT);
        return new ProjectView(
                title,
                formatPeriod(project.getStartAt(), project.getEndAt()),
                trimToNull(project.getRole()),
                trimToNull(project.getDescription()),
                trimToNull(project.getProgress()),
                joinNonBlank(", ", project.getSkills())
        );
    }

    private static EducationView toEducationView(EmployeeResumeEducationDto education) {
        String year = education.getEndYear() != null
                ? education.getEndYear() + " г"
                : education.getStartYear() != null ? education.getStartYear() + " г" : null;
        String line = joinNonBlank(", ",
                defaultIfBlank(education.getUniversity(), FALLBACK_EDUCATION),
                year,
                trimToNull(education.getSpeciality()));
        return new EducationView(line);
    }

    private static LanguageView toLanguageView(EmployeeResumeLanguageDto language) {
        return new LanguageView(joinNonBlank(" – ", trimToNull(language.getLanguage()), trimToNull(language.getLevel())));
    }

    private static void addField(List<FieldView> fields, String label, String value) {
        String trimmed = trimToNull(value);
        if (trimmed != null) {
            fields.add(new FieldView(label, trimmed));
        }
    }

    private static String formatDate(LocalDate date) {
        return date == null ? null : DATE_FORMAT.format(date);
    }

    private static String formatPeriod(LocalDate start, LocalDate end) {
        if (start == null && end == null) {
            return null;
        }
        String left = start == null ? UNKNOWN_START : formatMonthYear(start);
        String right = end == null ? PRESENT : formatMonthYear(end);
        return left + " – " + right;
    }

    private static String formatMonthYear(LocalDate date) {
        String value = MONTH_YEAR_FORMAT.format(date);
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String joinNonBlank(String delimiter, Collection<?> values) {
        if (values == null) {
            return "";
        }
        return joinNonBlank(delimiter, values.toArray());
    }

    private static String joinNonBlank(String delimiter, Object... values) {
        return Stream.of(values)
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.joining(delimiter));
    }

    private static String defaultIfBlank(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static <T, R> List<R> mapList(Collection<T> source, Function<T, R> mapper) {
        if (source == null) {
            return List.of();
        }
        return source.stream()
                .filter(Objects::nonNull)
                .map(mapper)
                .filter(Objects::nonNull)
                .toList();
    }

    public boolean isFieldsVisible() {
        return !fields.isEmpty();
    }

    public boolean isSkillsVisible() {
        return !skills.isEmpty();
    }

    public boolean isExperienceVisible() {
        return !projects.isEmpty();
    }

    public boolean isEducationVisible() {
        return !education.isEmpty();
    }

    public boolean isLanguagesVisible() {
        return !languages.isEmpty();
    }

    public String getSkillsText() {
        return String.join(", ", skills);
    }

    public record FieldView(String label, String value) {
    }

    public record ProjectView(
            String title,
            String period,
            String role,
            String responsibilities,
            String achievements,
            String stack
    ) {
        public boolean isPeriodVisible() {
            return !isBlank(period);
        }

        public boolean isRoleVisible() {
            return !isBlank(role);
        }

        public boolean isResponsibilitiesVisible() {
            return !isBlank(responsibilities);
        }

        public boolean isAchievementsVisible() {
            return !isBlank(achievements);
        }

        public boolean isStackVisible() {
            return !isBlank(stack);
        }
    }

    public record EducationView(String line) {
    }

    public record LanguageView(String line) {
    }
}
