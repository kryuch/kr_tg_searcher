package ru.kryuch.krtg.searcher.service.development;

import org.springframework.stereotype.Service;
import ru.kryuch.krtg.searcher.dto.developement.DevelopmentRoleDto;
import ru.kryuch.krtg.searcher.entity.development.DevelopmentRoleEntity;
import ru.kryuch.krtg.searcher.mapper.development.DevelopmentRoleMapper;
import ru.kryuch.krtg.searcher.repository.development.DevelopmentRoleRepository;
import ru.kryuch.krtg.searcher.service.AbstractService;

@Service
public class DevelopmentRoleService extends AbstractService<Long, DevelopmentRoleEntity, DevelopmentRoleDto, DevelopmentRoleMapper, DevelopmentRoleRepository> {

    public DevelopmentRoleService(final DevelopmentRoleRepository repository, final DevelopmentRoleMapper mapper) {
        super(repository, mapper, "Role");
    }

    public void add(String code, String name) {
        DevelopmentRoleEntity entity = new DevelopmentRoleEntity();
        entity.setCode(code);
        entity.setName(name);
        repository.save(entity);
    }
}
