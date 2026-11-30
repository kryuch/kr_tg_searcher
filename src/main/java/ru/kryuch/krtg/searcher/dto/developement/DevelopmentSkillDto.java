package ru.kryuch.krtg.searcher.dto.developement;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kryuch.krtg.searcher.dto.TDto;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentSkillDto implements TDto {

    private Long id;

    @NotBlank
    @Size(max = 8)
    private String code;

    @NotBlank
    @Size(max = 16)
    private String name;
}
