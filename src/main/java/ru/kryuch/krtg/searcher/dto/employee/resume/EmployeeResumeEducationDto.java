package ru.kryuch.krtg.searcher.dto.employee.resume;

import lombok.Data;

@Data
public class EmployeeResumeEducationDto {

    private Integer startYear;
    private Integer endYear;

    private String university;
    private String educationType;
    private String degree;
    private String speciality;
}
