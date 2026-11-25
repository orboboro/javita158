package org.generation.italy.javita158.services.tropico;

import org.generation.italy.javita158.model.tropico.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service // Indica a Spring che questa classe è un Service e può essere iniettata nei Controller
//@Component puù essere usata al posto di @Service, indica che è una componente, meglio Service che è più specifica
public class InMemoryTropicoService implements TropicoService {

    private int idGenerator = 3;
    private final Map<Integer, Resource> resources = new HashMap<>(
            Map.of(
                    1, new Resource(1, "steel", BigDecimal.TWO, true),
                    2, new Resource(2, "coal", BigDecimal.ONE, false)
            )
    );

    @Override
    public Collection<Resource> getResources() {
        return resources.values();
    }

    @Override
    public Optional<Resource> findById(int id) {
        return Optional.ofNullable(resources.get(id));
    }

    @Override
    public Resource create(Resource r) {
        int id = idGenerator++;
        r.setId(id);
        resources.put(id, r);
        return r;
    }

    @Override
    public boolean update(int id, Resource r) {
        if (!resources.containsKey(id)) {
            return false;
        }
        r.setId(id);
        resources.put(id, r);
        return true;
    }

    @Override
    public boolean delete(int id) {
        Resource old = resources.remove(id);
        return old != null;
    }
}
