package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Product;
import org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
// Questo @Sql prepara 2 categorie, 2 fornitori e 4 prodotti di test prima di ognuno dei 9 test
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__PR_CAT1__', 'Desc 1'),
            (-9102, '__PR_CAT2__', 'Desc 2');
        insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
            (-9101, '__PR_SUP_JP__', 'Taro', 'Sales', 'Addr', 'Tokyo', '__PR_JAPAN__', '111'),
            (-9102, '__PR_SUP_IT__', 'Mario', 'Sales', 'Addr', 'Rome', '__PR_ITALY__', '222');
        insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
            (-9101, 'P1', -9101, -9101, 10.00, 0),
            (-9102, 'P2', -9102, -9101, 20.00, 0),
            (-9103, 'P3', -9101, -9101, 30.00, 1),
            (-9104, 'P4', -9102, -9102, 50.00, 0);
        """)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository repository;

    @Test
    void testPr1_findByUnitPriceLessThan() {
        // 1. Cerco i prodotti con prezzo STRETTAMENTE minore di 20.00
        List<Product> result = repository.findByUnitPriceLessThan(new BigDecimal("20.00"));

        // 2. Solo -9101 (prezzo 10.00) è incluso; -9102 (prezzo 20.00 esatto) va escluso
        assertThat(result)
                .extracting(Product::getId)
                .contains(-9101)
                .doesNotContain(-9102, -9103, -9104);
    }

    @Test
    void testPr2_findByDiscontinued() {
        // 1. Cerco i prodotti ritirati dal commercio (discontinued = 1)
        List<Product> result = repository.findByDiscontinued(1);

        // 2. Solo -9103 ha discontinued = 1; gli altri hanno 0
        assertThat(result)
                .extracting(Product::getId)
                .contains(-9103)
                .doesNotContain(-9101, -9102, -9104);
    }

    @Test
    void testPr3_findByUnitPriceBetween() {
        // 1. Cerco i prodotti con prezzo compreso tra 10.00 e 20.00 INCLUSI, ordinati per prezzo e id
        List<Product> result = repository.findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(
                new BigDecimal("10.00"),
                new BigDecimal("20.00")
        );

        // 2. Deve includere sia -9101 (10.00) sia -9102 (20.00) nell'ordine esatto
        assertThat(result)
                .extracting(Product::getId)
                .containsSubsequence(-9101, -9102);
    }

    @Test
    void testPr4_findByCategoryName() {
        // 1. Cerco i prodotti della categoria "__PR_CAT1__" sia con metodo derivato sia con JPQL
        List<Product> derivata = repository.findByCategoryCategoryName("__PR_CAT1__");
        List<Product> jpql = repository.findByCategoryNameJpql("__PR_CAT1__");

        // 2. Entrambe devono trovare i 3 prodotti della categoria (-9101, -9102, -9103)
        assertThat(derivata)
                .extracting(Product::getId)
                .containsExactlyInAnyOrder(-9101, -9102, -9103);

        assertThat(jpql)
                .extracting(Product::getId)
                .containsExactlyInAnyOrder(-9101, -9102, -9103);
    }

    @Test
    void testPr5_findActiveByPriceBelowOrSupplierCountry() {
        // 1. Cerco prodotti ATTIVI (discontinued = 0) con prezzo < 15.00 OPPURE fornitore in "__PR_JAPAN__"
        List<Product> result = repository.findActiveByPriceBelowOrSupplierCountry(
                new BigDecimal("15.00"),
                "__PR_JAPAN__"
        );

        // 2. Solo -9101 viene restituito: -9103 ha fornitore Japan ma è ritirato (discontinued = 1), quindi va escluso!
        assertThat(result)
                .extracting(Product::getId)
                .filteredOn(id -> id < 0)//serve per trovare solo negativi, esclude dati già èresent nel DB
                .containsExactly(-9101);
    }

    @Test
    void testPr6_findPageByCategoryName() {
        // 1. Chiedo la prima pagina (indice 0) da 2 prodotti per "__PR_CAT1__", ordinata per unitPrice e id
        Pageable richiesta = PageRequest.of(0, 2, Sort.by("unitPrice", "id"));
        Page<Product> pagina = repository.findPageByCategoryName("__PR_CAT1__", richiesta);

        // 2. Nella categoria ci sono 3 prodotti totali: la prima pagina deve contenerne 2 (-9101 e -9102)
        assertThat(pagina.getContent()).hasSize(2);
        assertThat(pagina.getContent().get(0).getId()).isEqualTo(-9101);
        assertThat(pagina.getContent().get(1).getId()).isEqualTo(-9102);
        assertThat(pagina.getTotalElements()).isEqualTo(3);
    }

    @Test
    void testPr7_findByIdWithCategoryAndSupplier() {
        // 1. Cerco un prodotto esistente (-9101) caricando anche categoria e fornitore nella stessa query
        Optional<Product> trovato = repository.findByIdWithCategoryAndSupplier(-9101);
        assertThat(trovato).isPresent();
        assertThat(trovato.get().getCategory().getCategoryName()).isEqualTo("__PR_CAT1__");
        assertThat(trovato.get().getSupplier().getCompanyName()).isEqualTo("__PR_SUP_JP__");

        // 2. Cerco un ID inesistente (-999999) e verifico che restituisca Optional.empty()
        Optional<Product> nonTrovato = repository.findByIdWithCategoryAndSupplier(-999999);
        assertThat(nonTrovato).isEmpty();
    }

    @Test
    void testPr8_findProductsAboveAveragePrice() {
        // 1. Cerco i prodotti con prezzo superiore alla media di tutti i prodotti nel database
        List<Product> result = repository.findProductsAboveAveragePrice();

        // 2. Il prodotto -9104 (prezzo 50.00) è sicuramente sopra la media
        assertThat(result)
                .extracting(Product::getId)
                .contains(-9104);
    }

    @Test
    void testPr9_findCategorySummariesWithMinimumProducts() {
        // 1. Chiedo il riepilogo delle categorie che hanno almeno 3 prodotti (inclusi i ritirati)
        List<CategoryProductSummary> tutti = repository.findCategorySummariesWithMinimumProducts(3L);

        // 2. Filtro con un semplice ciclo for solo le categorie inserite da questo test (con ID negativo)
        List<CategoryProductSummary> mieCategorie = new ArrayList<>();
        for (CategoryProductSummary riga : tutti) {
            if (riga.getCategoryId() < 0) {
                mieCategorie.add(riga);
            }
        }

        // 3. Solo __PR_CAT1__ (-9101) ha 3 prodotti; __PR_CAT2__ (-9102) ne ha solo 1 e viene esclusa
        assertThat(mieCategorie).hasSize(1);
        assertThat(mieCategorie.get(0).getCategoryId()).isEqualTo(-9101);
        assertThat(mieCategorie.get(0).getProductCount()).isEqualTo(3L);
    }
}
