package ru.kryuch.krtg.searcher.repository.development;

import org.springframework.stereotype.Repository;

import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.repository.TRepository;

@Repository
public interface DevelopmentRoleRepository extends TRepository<DevelopmentRoleEntity, Long> {
}
