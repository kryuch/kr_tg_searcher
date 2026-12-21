package ru.kryuch.krtg.searcher.dto.employee;

import lombok.Data;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeEducationDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeLanguageDto;
import ru.kryuch.krtg.searcher.dto.employee.resume.EmployeeResumeProfileDto;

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
    private List<EmployeeResumeLanguageDto> languages;
    private List<EmployeeResumeProfileDto> profiles;
    private List<EmployeeResumeEducationDto> educations;

}
