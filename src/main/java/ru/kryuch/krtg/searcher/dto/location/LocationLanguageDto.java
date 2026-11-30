package ru.kryuch.krtg.searcher.dto.location;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kryuch.krtg.searcher.dto.TDto;

@Getter
@Setter
@NoArgsConstructor
public class LocationLanguageDto implements TDto {

    private Long id;

    @NotBlank
    @Size(max = 10)
    private String code;

    @NotBlank
    @Size(max = 255)
    private String name;
}