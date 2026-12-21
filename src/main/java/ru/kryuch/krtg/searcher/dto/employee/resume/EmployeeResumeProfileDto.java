package ru.kryuch.krtg.searcher.dto.employee.resume;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;
import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Data
public class EmployeeResumeProfileDto {

    private String name;

    private String developmentSpecialization;

    @JsonDeserialize(as = LinkedHashSet.class)
    private Set<String> skills;
    @JsonDeserialize(as = LinkedHashSet.class)
    private Set<String> grades;

    private BigDecimal ratePerHour;
    private List<EmployeeResumeProfileProjectDto> projects;

}
