package ru.kryuch.krtg.searcher.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.kryuch.krtg.searcher.dto.EmployeeDto;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeResumeDto;
import ru.kryuch.krtg.searcher.exception.BusinessException;
import ru.kryuch.krtg.searcher.service.EmployeeService;
import ru.kryuch.krtg.searcher.service.employee.EmployeeResumeBuilderService;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EmployeeImportTest {
    private final EmployeeService employees = mock(EmployeeService.class);
    private final EmployeeResumeBuilderService builder = mock(EmployeeResumeBuilderService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
        new EmployeeController(employees, mock(), mock(), builder)).build();

    @Test
    void importsFormText() throws Exception {
        EmployeeResumeDto resume = new EmployeeResumeDto();
        when(builder.parseResume("Иван, C++ & Java")).thenReturn(resume);
        when(employees.save(resume)).thenReturn(EmployeeDto.builder().build());

        mvc.perform(post("/employees/import").param("text", " Иван, C++ & Java "))
            .andExpect(redirectedUrl("/employees/"))
            .andExpect(flash().attributeExists("successMessage"));
        verify(employees).save(resume);
    }

    @Test
    void rejectsBlankTextBeforeCallingDeepSeek() throws Exception {
        mvc.perform(post("/employees/import").param("text", "  \n"))
            .andExpect(redirectedUrl("/employees/"))
            .andExpect(flash().attributeExists("errorMessage"));
        verifyNoInteractions(builder, employees);
    }

    @Test
    void skipsSavingWhenParsingFails() throws Exception {
        when(builder.parseResume("Текст")).thenThrow(new IllegalStateException());
        mvc.perform(post("/employees/import").param("text", "Текст"))
            .andExpect(redirectedUrl("/employees/"))
            .andExpect(flash().attributeExists("errorMessage"));
        verifyNoInteractions(employees);
    }

    @Test
    void displaysSaveValidationError() throws Exception {
        EmployeeResumeDto resume = new EmployeeResumeDto();
        when(builder.parseResume("Текст")).thenReturn(resume);
        when(employees.save(resume)).thenThrow(new BusinessException("Укажите дату рождения"));
        mvc.perform(post("/employees/import").param("text", "Текст"))
            .andExpect(redirectedUrl("/employees/"))
            .andExpect(flash().attribute("errorMessage", "Укажите дату рождения"))
            .andExpect(flash().attributeCount(1));
    }

    @Test
    void doesNotReportSuccessWhenSaveReturnsNull() throws Exception {
        EmployeeResumeDto resume = new EmployeeResumeDto();
        when(builder.parseResume("Текст")).thenReturn(resume);
        mvc.perform(post("/employees/import").param("text", "Текст"))
            .andExpect(flash().attributeExists("errorMessage"))
            .andExpect(flash().attributeCount(1));
        verify(employees).save(resume);
    }
}
