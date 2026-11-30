package ru.kryuch.krtg.searcher.dto.employee.resume;

import lombok.Data;

@Data
public class EmployeeResumeEducationDto {

    private Integer startYear;
    private Integer endYear;

    private String universityId;
    private String educationTypeId;
    private String degreeId;
    private String specialityId;
}
