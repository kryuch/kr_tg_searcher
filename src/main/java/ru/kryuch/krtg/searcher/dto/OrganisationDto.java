package ru.kryuch.krtg.searcher.dto;

import lombok.Data;

@Data
public class OrganisationDto implements TDto{

    private Long id;
    private String name;
    private String code;
    private String description;
}
