package ru.kryuch.krtg.searcher.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import ru.kryuch.krtg.searcher.controller.base.TBaseController;
import ru.kryuch.krtg.searcher.dto.OptionDto;
import ru.kryuch.krtg.searcher.dto.OrganisationDto;
import ru.kryuch.krtg.searcher.service.OrganisationService;

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/organisations")
public class OrganisationController extends TBaseController<OrganisationService> {


    public OrganisationController(final OrganisationService service) {
        super(service, "organisations");
    }

    @GetMapping("/values")
    @ResponseBody
    public List<OptionDto> getValues() {
        return service.getAll().stream()
            .sorted(Comparator.comparing(OrganisationDto::getName, String.CASE_INSENSITIVE_ORDER))
            .map(u -> new OptionDto(u.getId(), u.getName()))
            .toList();
    }

    @PostMapping("/add")
    @ResponseBody
    public void addValue(@RequestParam String name, @RequestParam String description) {
     //   service.add(name, description);
    }
}
