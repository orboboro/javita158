package org.generation.italy.javita158.services.tropico;

import org.generation.italy.javita158.model.tropico.Faction;
import org.generation.italy.javita158.model.tropico.Resource;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.Optional;

public interface TropicoService {
    Collection<Resource> getResources();

    Optional<Resource> findById(@PathVariable int id);

    boolean update(@PathVariable int id, @RequestBody Resource newResource);

    boolean delete(@PathVariable int id);

    Resource create(@RequestBody Resource r);

    Collection<Faction> getFactions();

    Optional<Faction> findFactionById(@PathVariable int id);

    Faction createFaction(@RequestBody Faction faction);

    boolean update(@PathVariable int id, @RequestBody Faction newFaction);

    boolean deleteFaction(@PathVariable int id);

    Collection<Faction> findFactionsByNameStartingWith(@RequestParam String prefix);

    Collection<Faction> findFactionByMinimumNumbers(@PathVariable int n);

    Collection<Faction> findFactionByMinimumRebelMembers(@PathVariable int n);

    Collection<Faction> findFactionWithRebelMembers();

    Collection<Faction> findResourcesByBuildingTypes(@PathVariable String... names);

    int mergeFactions(@PathVariable int sourceFactionId, int targetFactionId);
}
