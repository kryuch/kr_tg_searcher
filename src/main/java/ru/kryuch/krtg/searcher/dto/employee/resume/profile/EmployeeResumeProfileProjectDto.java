package ru.kryuch.krtg.searcher.dto.employee.resume.profile;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class EmployeeResumeProfileProjectDto {

    private String name;
    private String description;
    private String progress;
    private String organisation;
    private String role;
    private LocalDate startAt;
    private LocalDate endAt;
    @JsonDeserialize(as = LinkedHashSet.class)
    private Set<String> skills;

}
