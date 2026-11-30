package ru.kryuch.krtg.searcher.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import ru.kryuch.krtg.searcher.dto.OptionDto;
import ru.kryuch.krtg.searcher.dto.TDto;
import ru.kryuch.krtg.searcher.entity.TimestampedEntity;
import ru.kryuch.krtg.searcher.mapper.TMapper;

import java.util.Comparator;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class AbstractService <
    NUMBER,
    ENTITY extends TimestampedEntity,
    DTO extends TDto,
    MAPPER extends TMapper<ENTITY, DTO>,
    REPOSITORY extends JpaRepository<ENTITY, NUMBER>>{

    protected final REPOSITORY repository;
    protected final MAPPER mapper;
    protected final String entityName;

    public List<DTO> getAll() {
        return mapper.fromEntityList(repository.findAll());
    }

    public DTO get(NUMBER id) {
        return mapper.fromEntity(
            repository.findById(id)
                .orElseThrow(
                    () -> new IllegalArgumentException(String.format("{} with id={} not found: ", entityName, id)))
        );
    }

    public List<OptionDto> getAllAsOptions() {
        return getAll().stream()
            .sorted(Comparator.comparing(TDto::getName, String.CASE_INSENSITIVE_ORDER))
            .map(item -> new OptionDto(item.getId(), item.getName()))
            .toList();
    }

    @Transactional
    public void delete(NUMBER id) {
        repository.deleteById(id);
    }
}
