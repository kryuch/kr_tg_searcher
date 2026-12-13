package ru.kryuch.krtg.searcher.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.kryuch.krtg.searcher.dto.employee.EmployeeFilterForVacancyDto;
import ru.kryuch.krtg.searcher.type.vacancy.WorkFormat;

import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
@ActiveProfiles("test") // Optional: uses application-test.properties/yml if you have one
class EmployeeServiceTest {

    @Autowired
    private EmployeeService employeeService;

    @Test
    void getResumeIdsByFilter_shouldReturnNull_whenNotImplementedYet() {
        // Arrange
        EmployeeFilterForVacancyDto filter = EmployeeFilterForVacancyDto.builder()
            .gradeCodes(Set.of("JUNIOR", "MIDDLE"))
            .workFormat(WorkFormat.ON_SITE)
            .title("Java Developer")
            .isFulltime(true)
            .maxCount(5)
            .build();

        // Act
        List<Long> result = employeeService.getResumeIdsByFilter(filter);

        assertTrue(result.isEmpty());
        assertEquals(List.of(), result);
    }
}
