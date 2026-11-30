package ru.kryuch.krtg.searcher.dto.developement;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kryuch.krtg.searcher.dto.TDto;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentRoleDto implements TDto {

    private Long id;
    private String name;
    private String code;
}
