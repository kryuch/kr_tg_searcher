package ru.kryuch.krtg.searcher.controller.location;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import ru.kryuch.krtg.searcher.controller.base.TBaseController;
import ru.kryuch.krtg.searcher.dto.OptionDto;
import ru.kryuch.krtg.searcher.dto.location.LocationCityDto;
import ru.kryuch.krtg.searcher.service.location.LocationCityService;

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/location/cities")
public class LocationCityController extends TBaseController<LocationCityService> {

    public LocationCityController(final LocationCityService service) {
        super(service, "location/city");
    }

    @GetMapping("/values")
    @ResponseBody
    public List<OptionDto> getValues(@RequestParam Long stateId) {
        return service.getByStateId(stateId).stream()
            .sorted(Comparator.comparing(LocationCityDto::getName, String.CASE_INSENSITIVE_ORDER))
            .map(c -> new OptionDto(c.getId(), c.getName()))
            .toList();
    }
}
