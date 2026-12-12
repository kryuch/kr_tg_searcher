package ru.kryuch.krtg.searcher.repository.development;

import org.springframework.stereotype.Repository;

import ru.kryuch.krtg.searcher.entity.development.DevelopmentSkillEntity;
import ru.kryuch.krtg.searcher.repository.TRepository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DevelopmentSkillRepository extends TRepository<DevelopmentSkillEntity, Long> {

    List<DevelopmentSkillEntity> findAllByNameIn(Collection<String> names);

}
