package ru.kryuch.krtg.searcher.integration.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffRequestDto;

@Component
public class SkillstaffRequestClient {

    private final RestClient restClient;

    @Value("${skillstaff.request.url:http://localhost:8080/skillstaf/request}")
    private String url;

    @Value("${skillstaff.request.token:}")
    private String token;

    public SkillstaffRequestClient(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    public void send(VacancySkillstaffRequestDto dto) {

        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Skillstaff API token is not configured");
        }

        restClient.post()
                .uri(url)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .toBodilessEntity();
    }
}