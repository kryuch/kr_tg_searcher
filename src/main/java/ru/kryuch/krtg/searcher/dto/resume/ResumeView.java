package ru.kryuch.krtg.searcher.dto.resume;

import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;
import ru.kryuch.krtg.searcher.util.ProjectOrder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public record ResumeView(
        String fullName,
        String meta,
        List<EducationView> education,
        List<ProfileView> profiles
) {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter MONTH_YEAR_FORMAT = DateTimeFormatter.ofPattern("MM.yyyy");

    private static final String FALLBACK_TITLE = "Резюме";
    private static final String FALLBACK_EDUCATION = "Учебное заведение";
    private static final String FALLBACK_PROFILE = "Профиль";
    private static final String FALLBACK_PROJECT = "Проект";
    private static final String UNKNOWN_START = "…";
    private static final String PRESENT = "наст. время";

    public static ResumeView from(EmployeeResumeDto resume) {
        if (resume == null) {
            return new ResumeView(FALLBACK_TITLE, null, List.of(), List.of());
        }
        String name = joinNonBlank(" ", resume.getLastName(), resume.getFirstName(), resume.getMiddleName());
        String meta = joinNonBlank(" · ", formatDate(resume.getBirthDate()), resume.getGender(),
                resume.getCitizenship(), resume.getCity());
        return new ResumeView(
                defaultIfBlank(name, FALLBACK_TITLE),
                meta,
                mapList(resume.getEducations(), ResumeView::toEducationView),
                mapList(resume.getProfiles(), ResumeView::toProfileView)
        );
    }

    private static EducationView toEducationView(EmployeeResumeEducationDto education) {
        return new EducationView(
                defaultIfBlank(education.getUniversity(), FALLBACK_EDUCATION),
                joinNonBlank(", ", education.getEducationType(), education.getDegree(), education.getSpeciality()),
                formatRange(yearLabel(education.getStartYear()), yearLabel(education.getEndYear()))
        );
    }

    private static ProfileView toProfileView(EmployeeResumeProfileDto profile) {
        String specialization = profile.getDevelopmentSpecialization();
        String title = joinNonBlank(" · ", profile.getName(),
                Objects.equals(profile.getName(), specialization) ? null : specialization,
                joinNonBlank(", ", profile.getGrades()));
        return new ProfileView(
                defaultIfBlank(title, FALLBACK_PROFILE),
                mapList(profile.getSkills(), String::trim),
                Stream.ofNullable(profile.getProjects())
                        .flatMap(Collection::stream)
                        .filter(Objects::nonNull)
                        .sorted(new ProjectOrder())
                        .map(ResumeView::toProjectView)
                        .toList()
        );
    }

    private static ProjectView toProjectView(EmployeeResumeProfileProjectDto project) {
        String title = joinNonBlank(" — ", project.getName(), project.getOrganisation(), project.getRole());
        return new ProjectView(
                defaultIfBlank(title, FALLBACK_PROJECT),
                formatRange(formatMonthYear(project.getStartAt()), formatMonthYear(project.getEndAt())),
                joinNonBlank(" ", project.getDescription(), project.getProgress()),
                joinNonBlank(", ", project.getSkills())
        );
    }

    private static String formatDate(LocalDate date) {
        return date == null ? null : DATE_FORMAT.format(date);
    }

    private static String formatMonthYear(LocalDate date) {
        return date == null ? null : MONTH_YEAR_FORMAT.format(date);
    }

    private static String formatRange(String start, String end) {
        if (start == null && end == null) {
            return null;
        }
        return defaultIfBlank(start, UNKNOWN_START) + " — " + defaultIfBlank(end, PRESENT);
    }

    private static String yearLabel(Integer year) {
        return year == null ? null : String.valueOf(year);
    }

    private static <T, R> List<R> mapList(Collection<T> source, Function<T, R> mapper) {
        if (source == null) {
            return List.of();
        }
        return source.stream()
                .filter(Objects::nonNull)
                .map(mapper)
                .toList();
    }

    private static String joinNonBlank(String delimiter, Collection<?> values) {
        return values == null ? "" : joinNonBlank(delimiter, values.toArray());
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

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Вынести нестед классы в отдельные файлы не стал, т.к. они используются только в ResumeView и не имеют смысла без него.
    public record EducationView(String university, String details, String period) {

        public boolean isDetailsVisible() {
            return !isBlank(details);
        }

        public boolean isPeriodVisible() {
            return !isBlank(period);
        }
    }

    public record ProfileView(String title, List<String> skills, List<ProjectView> projects) {

        public boolean isSkillsVisible() {
            return !skills.isEmpty();
        }

        public boolean isProjectsVisible() {
            return !projects.isEmpty();
        }
    }

    public record ProjectView(String title, String period, String description, String technologies) {

        public boolean isPeriodVisible() {
            return !isBlank(period);
        }

        public boolean isDescriptionVisible() {
            return !isBlank(description);
        }

        public boolean isTechnologiesVisible() {
            return !isBlank(technologies);
        }
    }

    public record ProjectTimeline(LocalDateTime startDate, LocalDateTime endDate) implements Comparable<ProjectTimeline> {
        @Override
        public int compareTo(ProjectTimeline other) {
            if (this.startDate == null && other.startDate == null) {
                return 0;
            }
            if (this.startDate == null) {
                return 1;
            }
            if (other.startDate == null) {
                return -1;
            }
            return this.startDate.compareTo(other.startDate);
        }

    }
}
