package ru.kryuch.krtg.searcher.dto.employee.profile;

import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class EmployeeProfileProjectDto {

    private Long id;
    private String name;
    private String description;
    private String progress;
    private Long organisationId;
    private Long roleId;
    private LocalDate startAt;
    private LocalDate endAt;
    private Set<Long> skillIds;
}
