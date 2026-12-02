package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat; //importa in questo file un metodo statico senza mettere il nome della classe davanti
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Esempio per CA1: prepara i dati, chiama il repository, verifica il risultato.
 *
 * @DataJpaTest carica entity e repository e apre una transazione per ogni test.
 * Alla fine fa ROLLBACK, anche se il test fallisce: le categorie inserite scompaiono.
 * Non servono deleteAll(), @Commit o pulizie manuali; i dati esistenti restano intatti.
 *
 * @ActiveProfiles sceglie company indipendentemente dal profilo predefinito dell'app.
 * Replace.NONE usa il PostgreSQL configurato, senza sostituirlo con un database in memoria.
 * @Sql inserisce i dati prima di OGNI test, nella stessa transazione del test.
 * Usiamo id negativi riservati alle fixture: non dipendiamo dalla sequenza degli id,
 * che nel database importato può non essere allineata ai dati. Non la modifichiamo.
 * Anche i nomi __CA1_* sono riservati alle fixture (massimo 15 caratteri).
 * Il setup usa SQL: è indipendente dal metodo del repository che vogliamo verificare.
 *
 * Esecuzione: mvn -B -Dtest=CategoryRepositoryTest test
 */
@DataJpaTest(showSql = false) //UnitTest che necessita di Spring Data JPA (showSql = false per non ricevere output dal test)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // In un caso reale, è buona norma sostituire il database con un database di test
@ActiveProfiles("company") //fa partire l'app con il file del db company
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__CA1_MATCH__', 'Prima categoria del test'),
            (-9102, '__CA1_MATCH__', 'Seconda categoria del test'),
            (-9103, '__CA1_MATCH__X', 'Nome più lungo'),
            (-9104, '__ca1_match__', 'Nome in minuscolo');
        """) //permette di lanciare l'applicazione utilizzando degli id e nomi improbabili

class CategoryRepositoryTest {

    @Autowired // Segnala che facciamo field injaction: questa variabile sarà generata da Spring e iniettata come valore del field
    private CategoryRepository repository;

    @Test
    void findByCategoryNameReturnsAllAndOnlyExactMatches() {  //nome buono solo per i test, perchè non bisogna invocarlo, quindi anche se troppo lungo fa nulla
        // 1. ARRANGE: @Sql ha inserito due nomi uguali, uno più lungo e uno in minuscolo.

        // 2. ACT: chiamare il metodo che vogliamo verificare.
        var result = repository.findByCategoryName("__CA1_MATCH__");

        // 3. ASSERT: entrambe le corrispondenze, nessun altro risultato.
        // Non c'è ORDER BY: non presumiamo un ordine. Gli id sono quelli assegnati in @Sql.
        assertEquals(2, result.size()); //mi aspetto di trovare 2 righe che hanno lo stesso nome


        //primo modo per fare assertThat di sotto
        for(int i = 0; i < result.size(); i++){
            assertTrue(result.get(i).getId() == -9101 || result.get(i).getId() == -9102);
        }

        //secondo modo per fare assertThat di sotto
        boolean idMatch = result.stream().map(Category :: getId).allMatch(id -> id == -9101 || id == -9102);
        assertTrue(idMatch);

        assertThat(result)
                .extracting(Category::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    void findByCategoryNameReturnsAnEmptyListWhenNameDoesNotExist() {
        // ARRANGE: @Sql ha inserito quattro categorie, nessuna con il nome cercato.

        // ACT
        var result = repository.findByCategoryName("__CA1_NONE__");

        // ASSERT: una ricerca senza corrispondenze restituisce una lista vuota, non null.
        assertThat(result).isEmpty();
    }
}
