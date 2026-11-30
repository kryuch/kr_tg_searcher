package ru.kryuch.krtg.searcher.dto.developement;

import lombok.Value;
import ru.kryuch.krtg.searcher.dto.TDto;

@Value
public class DevelopmentGradeDto implements TDto {

    private final String code;
    private final String name;
    private final Integer level;
    private final Long id;
}
