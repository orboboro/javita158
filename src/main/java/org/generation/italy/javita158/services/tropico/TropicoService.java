package org.generation.italy.javita158.services.tropico;

import org.generation.italy.javita158.model.tropico.Resource;

import java.util.Collection;
import java.util.Optional;

public interface TropicoService {
    Collection<Resource> getResources();

    Optional<Resource> findById(int id);

    Resource create(Resource r);

    boolean update(int id, Resource r);

    boolean delete(int id);
}
