package org.generation.italy.javita158.controllers.tropico;

import org.generation.italy.javita158.model.tropico.Resource;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/resource") // Questo controller si rende disponibile a ricevere tutte le chiamate che cominciano
// con questa sringa (sarà il dispatcher servlet a smistare le richieste guardando a quali
// sono accettate da quali Controller)
public class ResourceController {

    private static int idGenerator = 3;
    private static Map<Integer, Resource> resources = new HashMap<>(
            Map.of(1, new Resource(1, "steel", BigDecimal.TWO, true),
                    2, new Resource(2, "coal", BigDecimal.ONE, false))
    );

    @GetMapping // Questo metodo rispode alle get, ma se la richiesta chima solo l'indirizzo del controller risponde sempre questo
    // metodo (volendo posso specificare l'indirizzo specifico a cui risponde questo metodo come parametro dell'annotazione)
    //Questo metodo ritornerà tutte le risorse
    public Collection<Resource> getResources() {
        return resources.values();
    }

    @GetMapping("/{id}") //indirizzo principale("/api/resource")/id, parte percorso diventa variabile
    //Quest ometodo tornerà la risolsas con un id specifico
    public Resource findById(@PathVariable int id) {//se URL coincide. @PathVariable("id") int id ,quando URL non coincide
        return resources.get(id);
    }

    @PutMapping("/{id}")
    public Resource update(@PathVariable int id, @RequestBody Resource r) {
        if (!resources.containsKey(id)) {
            return null;
        }//if serve perch>é il metodo update aggiorna un id già esistente quidn idevo assicurarmi prima che id esista
        resources.put(id, r); // Assicura che l'ID dell'oggetto coincida con quello nell'URL
        return r;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) {
        resources.remove(id);
    }

    @PostMapping
    public Resource create(@RequestBody Resource r) {
        int id = idGenerator++;
        r.setId(id); // Assegna all'oggetto l'ID appena generato (es. 3)
        resources.put(id, r); // Salva nella mappa usando il nuovo ID come chiave
        return r; // Restituisce l'oggetto aggiornato con il nuovo ID
    }

}
