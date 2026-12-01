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

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__CA1_MATCH__', 'Prima categoria del test'),
            (-9102, '__CA1_MATCH__', 'Seconda categoria del test'),
            (-9103, '__CA1_MATCH__X', 'Nome più lungo'),
            (-9104, '__ca1_match__', 'Nome in minuscolo');
        """)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository repository;

    // --- ESEMPI GIÀ PRESENTI PER CA1 ---

    @Test
    void findByCategoryNameReturnsAllAndOnlyExactMatches() {
        List<Category> result = repository.findByCategoryName("__CA1_MATCH__");

        assertThat(result)
                .extracting(Category::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    void findByCategoryNameReturnsAnEmptyListWhenNameDoesNotExist() {
        List<Category> result = repository.findByCategoryName("__CA1_NONE__");

        assertThat(result).isEmpty();
    }

    // --- NUOVI TEST AGGIUNTI PER CA2, CA3 E CA4 ---

    @Test
    // Questo @Sql vale solo per questo test e sostituisce temporaneamente quello di classe
    @Sql(statements = """
            insert into categories (categoryid, categoryname, description) values
                (-9201, '__CA2_B__', 'Contiene Dolcezza qui'),
                (-9202, '__CA2_A__', 'Tutto dolcezza minuscolo'),
                (-9203, '__CA2_A__', 'Altro dolcezza con id minore'),
                (-9204, '__CA2_C__', 'Nessuna corrispondenza');
            """)
    void testCa2_findByDescriptionContainingIgnoreCase() {
        // 1. Eseguo la ricerca ignorando maiuscole/minuscole ("DOLCEZZA" in maiuscolo)
        List<Category> result = repository.findByDescriptionContainingIgnoreCaseOrderByCategoryNameAscIdAsc("DOLCEZZA");

        // 2. Verifico di aver trovato esattamente 3 categorie (esclusa -9204)
        assertThat(result).hasSize(3);

        // 3. Verifico l'ordine esatto (prima per categoryName crescente, poi per id crescente):
        //    - primo:  -9203 (__CA2_A__, id più piccolo di -9202)
        //    - secondo: -9202 (__CA2_A__)
        //    - terzo:  -9201 (__CA2_B__)
        assertThat(result.get(0).getId()).isEqualTo(-9203);
        assertThat(result.get(1).getId()).isEqualTo(-9202);
        assertThat(result.get(2).getId()).isEqualTo(-9201);
    }

    @Test
    void testCa3_findByCategoryNameJpql() {
        // Questo test usa i dati dell'@Sql in cima alla classe (-9101 e -9102)

        // 1. Chiamo sia il metodo derivato (CA1) sia quello scritto in JPQL (CA3)
        List<Category> risultatoDerivata = repository.findByCategoryName("__CA1_MATCH__");
        List<Category> risultatoJpql = repository.findByCategoryNameJpql("__CA1_MATCH__");

        // 2. Verifico che la query JPQL abbia trovato esattamente 2 categorie
        assertThat(risultatoJpql).hasSize(2);

        // 3. Estraggo gli ID da entrambe le liste e verifico che coincidano
        List<Integer> idDerivata = risultatoDerivata.stream().map(Category::getId).toList();
        List<Integer> idJpql = risultatoJpql.stream().map(Category::getId).toList();

        assertThat(idJpql).containsExactlyInAnyOrderElementsOf(idDerivata);
    }

    @Test
    // Inserisco due categorie nuove (senza alcun prodotto collegato) con ID negativi
    @Sql(statements = """
            insert into categories (categoryid, categoryname, description) values
                (-9402, '__CA4_EMPTY2__', 'Categoria senza prodotti 2'),
                (-9401, '__CA4_EMPTY1__', 'Categoria senza prodotti 1');
            """)
    void testCa4_findCategoriesWithoutProducts() {
        // 1. Cerco tutte le categorie che non hanno prodotti associati
        List<Category> result = repository.findCategoriesWithoutProducts();

        // 2. Poiché nel DB potrebbero esserci altre categorie vuote preesistenti,
        //    verifico che le nostre due categorie siano presenti e nell'ordine corretto (-9402 prima di -9401)
        assertThat(result)
                .extracting(Category::getId)
                .containsSubsequence(-9402, -9401);
    }
}
