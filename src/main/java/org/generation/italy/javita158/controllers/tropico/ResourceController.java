package org.generation.italy.javita158.controllers.tropico;

import org.generation.italy.javita158.dtos.tropico.ResourceDTO;
import org.generation.italy.javita158.model.tropico.Resource;
import org.generation.italy.javita158.services.tropico.TropicoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Optional;

@RestController
@RequestMapping("/api/resource") // Questo controller si rende disponibile a ricevere tutte le chiamate che cominciano
// con questa sringa (sarà il dispatcher servlet a smistare le richieste guardando a quali
// sono accettate da quali Controller)
public class ResourceController {

    private final TropicoService service;

    public ResourceController(TropicoService service) {
        this.service = service;
    }

    @GetMapping // Questo metodo rispode alle get, ma se la richiesta chima solo l'indirizzo del controller risponde sempre questo
    // metodo (volendo posso specificare l'indirizzo specifico a cui risponde questo metodo come parametro dell'annotazione)
    //Questo metodo ritornerà tutte le risorse
    public ResponseEntity<Collection<ResourceDTO>> getResources() {
        Collection<Resource> resCol = service.getResources();
        Collection<ResourceDTO> dtoCol = resCol.stream()
                .map(ResourceDTO::new)
                .toList();
        return ResponseEntity.ok(dtoCol);
    }



    @GetMapping("/{id}") //indirizzo principale("/api/resource")/id, parte percorso diventa variabile
    //Quest ometodo tornerà la risolsas con un id specifico
    public ResponseEntity<ResourceDTO> findById(@PathVariable int id) {//se URL coincide. @PathVariable("id") int id ,quando URL non coincide
        Optional<Resource> or = service.findById(id);
        if (or.isEmpty()){
            return ResponseEntity.notFound().build(); //design pattern classico build()
        }
        Resource r = or.get();
        ResourceDTO rd = new ResourceDTO(r);
        return ResponseEntity.ok().body(rd);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable int id, @RequestBody Resource r) {//parametro preso dal body della richiesta
        if(!service.update(id, r)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable int id) {
        service.delete(id);
    }

    @PostMapping
    public Resource create(@RequestBody Resource r) {
        return service.create(r);
    }
}
