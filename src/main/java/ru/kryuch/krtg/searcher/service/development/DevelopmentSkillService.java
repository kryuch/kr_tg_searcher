package ru.kryuch.krtg.searcher.service.development;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kryuch.krtg.searcher.dto.developement.DevelopmentSkillDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.mapper.development.DevelopmentSkillMapper;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentSkillRepository;
import ru.kryuch.krtg.searcher.service.AbstractService;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class DevelopmentSkillService extends AbstractService<Long, DevelopmentSkillEntity, DevelopmentSkillDto, DevelopmentSkillMapper, DevelopmentSkillRepository> {


    public DevelopmentSkillService(final DevelopmentSkillRepository repository, final DevelopmentSkillMapper mapper) {
        super(repository, mapper, "DevelopmentSkill");
    }

    public void add(String code, String name) {
        DevelopmentSkillEntity entity = new DevelopmentSkillEntity();
        entity.setCode(code);
        entity.setName(name);
        repository.save(entity);
    }

    public void add(String values) {
        List<String> names = Arrays.stream(values.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList();

        Set<String> existing = repository.findAllByNameIn(names)
            .stream()
            .map(DevelopmentSkillEntity::getName)
            .collect(Collectors.toSet());

        List<DevelopmentSkillEntity> items = names.stream()
            .filter(n -> !existing.contains(n))
            .map(n -> {
                DevelopmentSkillEntity e = new DevelopmentSkillEntity();
                e.setName(n);
                e.setCode(n.replace(' ', '_'));
                return e;
            })
            .toList();

        if (!items.isEmpty()) {
            repository.saveAll(items);
        }
    }
}
