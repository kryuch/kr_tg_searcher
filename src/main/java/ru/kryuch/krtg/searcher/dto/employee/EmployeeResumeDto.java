package ru.kryuch.krtg.searcher.dto.employee;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

@Data
public class EmployeeResumeDto {

    private String lastName;
    private String firstName;
    private String middleName;
    private String gender;
    private LocalDate birthDate;
    private String citizenship;
    private String city;
    private String state;
    private List<EmployeeContactDto> contacts;
    private List <EmployeeLanguageDto> languages;
    private List <EmployeeProfileDto> profiles;
    private List <EmployeeEducationDto> educations;

}
