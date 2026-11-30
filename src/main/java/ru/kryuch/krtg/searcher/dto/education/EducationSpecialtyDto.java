package ru.kryuch.krtg.searcher.dto.education;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kryuch.krtg.searcher.dto.TDto;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EducationSpecialtyDto implements TDto {

    private Long id;
    private String code;
    private String name;

}
