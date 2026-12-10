package ru.kryuch.krtg.searcher.controller.api;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.kryuch.krtg.searcher.dto.vacancy.VacancySkillstaffRequestDto;

@Slf4j
@RestController
public class SkillstaffRequestController {

    @PostMapping("/skillstaf/request")
    public void request(@RequestBody VacancySkillstaffRequestDto dto) {

        log.info("SkillstaffRequestController::request (externalId={})",
                dto.getExternalId());
    }
}