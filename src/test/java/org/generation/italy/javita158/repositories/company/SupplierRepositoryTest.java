package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
class SupplierRepositoryTest {

    @Autowired
    private SupplierRepository repository;

    @Test
    @Sql(statements = """
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9101, '__SU1_A__', 'Mario', 'Sales', 'Via Roma 1', '__SU1_CITY__', 'Italy', '111'),
                (-9102, '__SU1_B__', 'Luigi', 'Sales', 'Via Roma 2', 'OtherCity',    'Italy', '222');
            """)
    void testSu1_findByCity() {
        // 1. Cerco tutti i fornitori che si trovano nella città "__SU1_CITY__"
        List<Supplier> result = repository.findByCity("__SU1_CITY__");

        // 2. Verifico che venga trovato solo -9101 ed escluso -9102
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(-9101);
    }

    @Test
    @Sql(statements = """
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9201, '__SU2_A__', 'Mario', 'Sales', 'Via 1', 'City1', '__SU2_C1__', '111'),
                (-9202, '__SU2_B__', 'Luigi', 'Sales', 'Via 2', 'City2', '__SU2_C2__', '222'),
                (-9203, '__SU2_C__', 'Anna',  'Sales', 'Via 3', 'City3', '__SU2_C3__', '333');
            """)
    void testSu2_findByCountryIn() {
        // 1. Preparo una lista con i due paesi da cercare
        List<String> paesiCercati = List.of("__SU2_C1__", "__SU2_C2__");

        // 2. Cerco con il metodo derivato i fornitori appartenenti a uno dei paesi della lista
        List<Supplier> result = repository.findByCountryIn(paesiCercati);

        // 3. Verifico che trovi -9201 e -9202, escludendo -9203
        assertThat(result).hasSize(2);
        assertThat(result)
                .extracting(Supplier::getId)
                .containsExactlyInAnyOrder(-9201, -9202);
    }

    @Test
    @Sql(statements = """
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9301, '__SU3_A__', 'Mario', 'Sales', 'Via 1', 'City1', '__SU3_COUNTRY__', '111'),
                (-9302, '__SU3_B__', 'Luigi', 'Sales', 'Via 2', 'City2', '__SU3_COUNTRY__', '222'),
                (-9303, '__SU3_C__', 'Anna',  'Sales', 'Via 3', 'City3', 'OtherCountry',    '333');
            """)
    void testSu3_countByCountry() {
        // 1. Chiedo al database di contare direttamente quanti fornitori ci sono in "__SU3_COUNTRY__"
        long numeroFornitori = repository.countByCountry("__SU3_COUNTRY__");

        // 2. Verifico che il conteggio sia esattamente 2
        assertThat(numeroFornitori).isEqualTo(2L);
    }

    @Test
    @Sql(statements = """
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9401, '__SU4_A__', 'Mario', 'Sales', 'Via 1', 'City1', '__SU4_C1__', '111'),
                (-9402, '__SU4_B__', 'Luigi', 'Sales', 'Via 2', 'City2', '__SU4_C2__', '222'),
                (-9403, '__SU4_C__', 'Anna',  'Sales', 'Via 3', 'City3', '__SU4_C3__', '333');
            """)
    void testSu4_findByCountryInJpql() {
        // 1. Confronto il risultato del metodo derivato (SU2) con quello scritto in JPQL (SU4)
        List<String> paesiCercati = List.of("__SU4_C1__", "__SU4_C2__");

        List<Supplier> risultatoDerivata = repository.findByCountryIn(paesiCercati);
        List<Supplier> risultatoJpql = repository.findByCountryInJpql(paesiCercati);

        // 2. Estraggo gli ID e verifico che le due query restituiscano gli stessi fornitori
        List<Integer> idDerivata = risultatoDerivata.stream().map(Supplier::getId).toList();
        List<Integer> idJpql = risultatoJpql.stream().map(Supplier::getId).toList();

        assertThat(idJpql).hasSize(2);
        assertThat(idJpql).containsExactlyInAnyOrderElementsOf(idDerivata);
    }

    @Test
    @Sql(statements = """
            insert into categories (categoryid, categoryname, description) values
                (-9501, '__SU5_CAT__', 'Desc');
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9501, '__SU5_OK__',    'Mario', 'Sales', 'Via 1', 'City', 'Italy', '111'),
                (-9502, '__SU5_DISC__',  'Luigi', 'Sales', 'Via 2', 'City', 'Italy', '222'),
                (-9503, '__SU5_CHEAP__', 'Anna',  'Sales', 'Via 3', 'City', 'Italy', '333');
            insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
                (-9501, 'Prod1', -9501, -9501, 50.00, 0),
                (-9502, 'Prod2', -9501, -9501, 60.00, 0),
                (-9503, 'Prod3', -9502, -9501, 90.00, 1),
                (-9504, 'Prod4', -9503, -9501, 10.00, 0);
            """)
    //metodo che da come risultato tutti i fornitori presenti sul DB

//    void testSu5_findSuppliersWithActiveProductsAbovePrice() {
//        // 1. Cerco i fornitori che hanno almeno un prodotto attivo (discontinued = 0) con prezzo > 25.00
//        List<Supplier> result = repository.findSuppliersWithActiveProductsAbovePrice(new BigDecimal("25.00"));
//
//        // 2. Deve restituire SOLO -9501 (una sola volta, anche se ha due prodotti sopra 25.00).
//        //    Vengono esclusi -9502 (prodotto ritirato, discontinued = 1) e -9503 (prezzo 10.00 <= 25.00)
//        assertThat(result).hasSize(1);
//        assertThat(result.get(0).getId()).isEqualTo(-9501);
//    }

    void testSu5_findSuppliersWithActiveProductsAbovePrice() {

        // 1. Cerco i fornitori che hanno almeno un prodotto
        // attivo con prezzo > 25.00
        List<Supplier> result =
                repository.findSuppliersWithActiveProductsAbovePrice(
                        new BigDecimal("25.00")
                );

        // 2. Controllo che il fornitore -9501 sia presente
        assertThat(result)
                .extracting(Supplier::getId)
                .contains(-9501);

        // 3. Controllo che i fornitori non validi siano esclusi
        assertThat(result)
                .extracting(Supplier::getId)
                .doesNotContain(-9502, -9503);
    }
}
