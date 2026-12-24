package ru.kryuch.krtg.searcher.util;

import ru.kryuch.krtg.searcher.dto.employee.resume.profile.EmployeeResumeProfileProjectDto;

import java.util.Comparator;

public final class ProjectOrder implements Comparator<EmployeeResumeProfileProjectDto> {

    @Override
    public int compare(EmployeeResumeProfileProjectDto first, EmployeeResumeProfileProjectDto second) {
        return Comparator
                .comparing(EmployeeResumeProfileProjectDto::getEndAt, Comparator.nullsFirst(Comparator.reverseOrder()))
                .thenComparing(EmployeeResumeProfileProjectDto::getStartAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .compare(first, second);
    }
}
