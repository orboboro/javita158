package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // In un caso reale, è buona norma sostituire il database con un database di test
@ActiveProfiles("company")
//
// Dati aggiunti per CA2-CA4 (id -9105..-9108):
//
//   categoria  nome      description                       prodotti
//   -9101      __CA1_MATCH__  ...                          -9101 (in vendita)
//   -9105      __CA2_B   'contiene __ca2_kw__ in minuscolo' -9102 (RITIRATO: conta comunque)
//   -9106      __CA2_A   'testo __CA2_KW__ maiuscolo'      nessuno
//   -9107      __CA2_A   '__Ca2_Kw__ all''inizio'          nessuno  (stesso nome di -9106)
//   -9108      __CA2_C   'abca2xkwcd'                      nessuno  ("_" jolly: NON deve corrispondere)
//   -9102, -9103, -9104                                    nessuno
//
// Nel database reale c'è già una categoria senza prodotti: per CA4 filtrare gli id -9108..-9101.
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__CA1_MATCH__', 'Prima categoria del test'),
            (-9102, '__CA1_MATCH__', 'Seconda categoria del test'),
            (-9103, '__CA1_MATCH__X', 'Nome più lungo'),
            (-9104, '__ca1_match__', 'Nome in minuscolo'),
            (-9105, '__CA2_B', 'contiene __ca2_kw__ in minuscolo'),
            (-9106, '__CA2_A', 'testo __CA2_KW__ maiuscolo'),
            (-9107, '__CA2_A', '__Ca2_Kw__ all''inizio'),
            (-9108, '__CA2_C', 'abca2xkwcd');

        insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
            (-9190, '__CA_SUP', 'Test', 'Owner', 'Via Test', 'Roma', null, null, 'Italy', '000', null);

        insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
            (-9101, '__CA_P1', -9190, -9101, 10.00, 0),
            (-9102, '__CA_P2', -9190, -9105, 10.00, 1);
        """)
class CategoryRepositoryTest {

    @Autowired // Segnala che facciamo field injaction: questa variabile sarà generata da Spring e iniettata come valore del field
    private CategoryRepository repository;

    @Test
    void findByCategoryNameReturnsAllAndOnlyExactMatches() {
        // 1. ARRANGE: @Sql ha inserito due nomi uguali, uno più lungo e uno in minuscolo.

        // 2. ACT: chiamare il metodo che vogliamo verificare.
        var result = repository.findByCategoryName("__CA1_MATCH__");

        // 3. ASSERT: entrambe le corrispondenze, nessun altro risultato.
        // Non c'è ORDER BY: non presumiamo un ordine. Gli id sono quelli assegnati in @Sql.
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

    @Test
    void findByDescriptionContainingIgnoreCaseOrderByCategoryNameAscIdAsc() {
        // La stessa parola in due grafie diverse deve dare la stessa sequenza.
        for (String text : List.of("__CA2_KW__", "__ca2_kw__")) {
            var result = repository.findByDescriptionContainingIgnoreCaseOrderByCategoryNameAscIdAsc(text);

            // -9107 e -9106 si chiamano entrambi "__CA2_A": vince l'id più piccolo; poi "__CA2_B".
            // Il testo è all'inizio (-9107) o in mezzo (-9106, -9105).
            // NON -9108 ("abca2xkwcd"): corrisponderebbe solo se "_" fosse trattato come jolly.
            assertThat(result)
                    .as("ricerca con '%s'", text)
                    .extracting(Category::getId)
                    .containsExactly(-9107, -9106, -9105);
        }

        assertThat(repository.findByDescriptionContainingIgnoreCaseOrderByCategoryNameAscIdAsc("__CA2_NESSUNO__"))
                .isEmpty();
    }

    @Test
    void findByCategoryNameJPQA() {
        var derived = repository.findByCategoryName("__CA1_MATCH__");
        var jpql = repository.findByCategoryNameJPQA("__CA1_MATCH__");

        // Stesso INSIEME di id della versione derivata (CA1).
        assertThat(jpql)
                .extracting(Category::getId)
                .containsExactlyInAnyOrder(-9101, -9102)
                .containsExactlyInAnyOrderElementsOf(derived.stream().map(Category::getId).toList());

        assertThat(repository.findByCategoryNameJPQA("__CA1_NONE__")).isEmpty();
    }

    @Test
    void findCategoriesWithoutProducts() {
        // Nel database reale c'è già una categoria senza prodotti: teniamo solo le nostre.
        // NON -9101: ha un prodotto in vendita.
        // NON -9105: il suo unico prodotto è RITIRATO, ma è pur sempre un prodotto.
        assertThat(repository.findCategoriesWithoutProducts())
                .extracting(Category::getId)
                .filteredOn(id -> id >= -9108 && id <= -9101)
                .containsExactly(-9108, -9107, -9106, -9104, -9103, -9102);
    }
}
