package ru.kryuch.krtg.searcher.helper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffRequestDto;
import ru.kryuch.krtg.searcher.type.vacancy.WorkFormat;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SkillstaffMailParser {

    private static final Pattern CATEGORY =
            Pattern.compile("^В категории «(.+)»$");

    private static final Pattern REQUEST_PATH =
            Pattern.compile("^/actual-requests/(\\d+)/?$");

    private static final Pattern AMOUNT =
            Pattern.compile("^\\s*(\\d+(?:[.,]\\d+)?)");

    private static final Pattern DATE_UNTIL =
            Pattern.compile("до\\s+(\\d{2}\\.\\d{2}\\.\\d{4})");

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public List<VacancySkillstaffRequestDto> parse(String html) {

        if (html == null || html.isBlank()) {
            return List.of();
        }

        Document document = Jsoup.parse(html);

        List<VacancySkillstaffRequestDto> result = new ArrayList<>();

        for (Element link : document.select("a[href]")) {

            if (!"Смотреть детали".equals(link.text())) {
                continue;
            }

            Element block = link.parent().parent();

            if (block.childrenSize() < 6) {
                continue;
            }

            String externalId = getExternalId(link.attr("href"));

            if (externalId == null) {
                continue;
            }

            VacancySkillstaffRequestDto dto =
                    new VacancySkillstaffRequestDto();

            dto.setExternalId(externalId);
            dto.setUrl("https://skillstaff.ru/actual-requests/"
                    + externalId + "/");

            dto.setCategory(getCategory(block));
            dto.setIndustry(block.child(0).text());
            dto.setTitle(block.child(1).text());

            Set<String> grades = new LinkedHashSet<>();

            for (Element grade : block.child(2).children()) {
                if (!grade.text().isBlank()) {
                    grades.add(grade.text()
                            .toUpperCase(Locale.ROOT)
                            .replace("+", "_PLUS"));
                }
            }

            dto.setGrades(grades);

            for (Element field : block.child(3).children()) {

                if (field.childrenSize() < 2) {
                    continue;
                }

                String label = field.child(0).text();
                String value = field.child(1).text();

                switch (label) {
                    case "Ставка" -> parseRate(value, dto);

                    case "Кол-во специалистов" ->
                            dto.setSpecialistsCount(Integer.valueOf(value));

                    case "Формат взаимодействия" ->
                            dto.setWorkFormat(parseWorkFormat(value));

                    case "Длительность проекта" ->
                            parseDuration(value, dto);
                }
            }

            dto.setDescription(block.child(4).wholeText().trim());
            dto.setRawText(block.text());

            result.add(dto);
        }

        return result;
    }

    private String getCategory(Element block) {

        Element sibling = block.previousElementSibling();

        while (sibling != null) {

            Matcher matcher = CATEGORY.matcher(sibling.ownText());

            if (matcher.matches()) {
                return matcher.group(1);
            }

            sibling = sibling.previousElementSibling();
        }

        return null;
    }

    private String getExternalId(String href) {

        try {
            URI uri = URI.create(href);

            if ("send.skillstaff.ru".equalsIgnoreCase(uri.getHost())) {

                String query = uri.getRawQuery();

                if (query == null) {
                    return null;
                }

                for (String parameter : query.split("&")) {

                    if (parameter.startsWith("url=")) {

                        String encoded = URLDecoder.decode(
                                parameter.substring(4),
                                StandardCharsets.UTF_8
                        ).replace('~', '=');

                        String decoded = new String(
                                Base64.getUrlDecoder().decode(encoded),
                                StandardCharsets.UTF_8
                        );

                        uri = URI.create(decoded);

                        break;
                    }
                }
            }

            if (!"skillstaff.ru".equalsIgnoreCase(uri.getHost())) {
                return null;
            }

            Matcher matcher = REQUEST_PATH.matcher(uri.getPath());

            return matcher.matches() ? matcher.group(1) : null;

        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void parseRate(String value,
                           VacancySkillstaffRequestDto dto) {

        if (value.toLowerCase(Locale.ROOT).contains("открыт")) {
            dto.setRateOpen(true);
            return;
        }

        for (String part : value.split(";")) {

            Matcher matcher = AMOUNT.matcher(part);

            if (!matcher.find()) {
                continue;
            }

            BigDecimal amount = new BigDecimal(
                    matcher.group(1).replace(',', '.')
            );

            if (part.toLowerCase(Locale.ROOT).contains("нерезидент")) {
                dto.setRateNonResident(amount);
            } else {
                dto.setRateResident(amount);
            }
        }

        if (dto.getRateResident() != null
                || dto.getRateNonResident() != null) {
            dto.setRateOpen(false);
        }
    }

    private WorkFormat parseWorkFormat(String value) {

        String format = value.toLowerCase(Locale.ROOT);

        if (format.startsWith("удал")) {
            return WorkFormat.REMOTE;
        }

        if (format.contains("гибрид")) {
            return WorkFormat.HYBRID;
        }

        if (format.contains("офис")) {
            return WorkFormat.ON_SITE;
        }

        return null;
    }

    private void parseDuration(String value,
                               VacancySkillstaffRequestDto dto) {

        dto.setDurationText(value);

        Matcher matcher = DATE_UNTIL.matcher(value);

        if (matcher.find()) {
            dto.setEndDate(LocalDate.parse(matcher.group(1), DATE));
        }
    }
}