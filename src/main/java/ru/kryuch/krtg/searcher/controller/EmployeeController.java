package ru.kryuch.krtg.searcher.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.kryuch.krtg.searcher.controller.base.TBaseController;
import ru.kryuch.krtg.searcher.dto.EmployeeDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeProfileDto;
import ru.kryuch.krtg.searcher.dto.location.LocationStateDto;
import ru.kryuch.krtg.searcher.service.EmployeeService;

import java.util.List;

@Controller
@Slf4j
@RequestMapping("/employees")
public class EmployeeController extends TBaseController<EmployeeService> {

    private final ObjectMapper objectMapper;

    public EmployeeController(final EmployeeService service, final ObjectMapper objectMapper) {
        super(service, "employee");
        this.objectMapper = objectMapper;
    }

    private static final String DEFAULT_COUNTRY_CODE = "RU";

    @GetMapping("/add")
    public String showAddForm(Model model) {
        List<LocationStateDto> states = ((EmployeeService)service).getStates();
        Long defaultStateId = states.stream()
            .filter(s -> DEFAULT_COUNTRY_CODE.equals(s.getCode()))
            .map(LocationStateDto::getId)
            .findFirst()
            .orElse(null);

        model.addAttribute("employee", EmployeeDto.builder()
            .citizenshipId(defaultStateId)
            .stateId(defaultStateId)
            .build());

        setValuesToForm(model);
        return renderer(templateName + "/edit", model);
    }

    @GetMapping("/{employeeId}")
    public String edit(@PathVariable("employeeId") Long employeeId, Model model) {
        EmployeeDto employee = service.get(employeeId);
        model.addAttribute("employee", employee);
        try {
            model.addAttribute("employeeJson", objectMapper.writeValueAsString(employee));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось сериализовать сотрудника", e);
        }
        setValuesToForm(model);
        return renderer(templateName + "/edit", model);
    }

    @PostMapping("/save")
    public String save(@ModelAttribute("employee") EmployeeDto employee,
                       BindingResult bindingResult,
                       RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                "Некорректные данные в форме: " + bindingResult.getFieldError().getField());
            return "redirect:/employees/add";
        }

        try {
            removeEmptyItems(employee);
            EmployeeDto saved = service.save(employee);
            log.info("EmployeeController::save saved employee id={}", saved.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Сотрудник сохранён");
            return "redirect:/employees/";
        } catch (Exception e) {
            log.error("Не удалось сохранить сотрудника", e);
            redirectAttributes.addFlashAttribute("errorMessage", "Не удалось сохранить: " + e.getMessage());
            return "redirect:/employees/add";
        }
    }

    private void setValuesToForm(Model model) {
        List<LocationStateDto> states = ((EmployeeService)service).getStates();
        model.addAttribute("citizenships", states);
        model.addAttribute("states", states);
        model.addAttribute("universities", ((EmployeeService)service).getUniversities());
        model.addAttribute("specialities", ((EmployeeService)service).getSpecialities());
        model.addAttribute("educationDegree", ((EmployeeService)service).getEducationDegree());
        model.addAttribute("educationTypes", ((EmployeeService)service).getEducationTypes());
        model.addAttribute("specializations", ((EmployeeService)service).getDevelopmentSpecializations());
        model.addAttribute("skills", ((EmployeeService)service).getDevelopmentSkills());
        model.addAttribute("roles", ((EmployeeService)service).getDevelopmentRoles());
        model.addAttribute("grades", ((EmployeeService)service).getDevelopmentGrades());
        model.addAttribute("languages", ((EmployeeService)service).getLanguages());
        model.addAttribute("organisations", ((EmployeeService)service).getOrganisations());
    }

    /** Форма всегда шлёт пустые контакты, профиль и проект по умолчанию, поэтому незаполненное убираем. */
    private void removeEmptyItems(EmployeeDto employee) {
        if (employee.getContacts() != null) {
            employee.getContacts().removeIf(c -> c == null || isBlank(c.getValue()));
        }
        List<EmployeeProfileDto> profiles = employee.getProfiles();
        if (profiles != null) {
            profiles.forEach(p -> {
                if (p != null && p.getProjects() != null) {
                    p.getProjects().removeIf(pr -> pr == null || isBlank(pr.getName()));
                }
            });
            profiles.removeIf(p -> p == null || isBlank(p.getName()));
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
