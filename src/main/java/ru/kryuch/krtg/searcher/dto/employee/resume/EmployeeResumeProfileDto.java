package ru.kryuch.krtg.searcher.dto.employee.resume;

import lombok.Data;
import ru.kryuch.krtg.searcher.dto.employee.profile.EmployeeProfileProjectDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Data
public class EmployeeResumeProfileDto {

    private String name;

    private String developmentSpecialization;

    private Set<String> skills;
    private Set<String> grades;

    private BigDecimal ratePerHour;
    private List<EmployeeProfileProjectDto> projects;

}
