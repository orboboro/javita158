package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
// Questo @Sql prepara i dati di base prima di ognuno dei 7 test
@Sql(statements = """
        insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
            (-9101, 'Mgr', 'M', 'Mgr', 'Mr.', '1970-01-01 00:00:00', '2010-01-01 00:00:00', 'A', 'C', 'Country', '111', null),
            (-9102, 'Rep', 'R', 'Rep', 'Ms.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'A', 'C', 'Country', '222', -9101);
        insert into shippers (shipperid, companyname, phone) values
            (-9101, 'Ship', '111');
        insert into customers (custid, companyname, contactname, contacttitle, address, city, country, phone) values
            (-9101, 'Cust1', 'C1', 'T1', 'A', 'C', '__OR_COUNTRY__', '111');
        insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
            (-9101, -9101, -9102, '2025-05-10 10:00:00', '2025-05-15 00:00:00', null,                  -9101, 10.00, 'S', 'A', 'C', '__OR_DEST__'),
            (-9102, -9101, -9102, '2025-05-10 23:00:00', '2025-05-15 00:00:00', '2025-05-16 00:00:00', -9101, 50.00, 'S', 'A', 'C', '__OR_DEST__'),
            (-9103, null,  -9101, '2025-05-11 00:00:00', '2025-05-15 00:00:00', '2025-05-15 00:00:00', -9101, 90.00, 'S', 'A', 'C', '__OR_DEST__');
        """)
class OrderRepositoryTest {

    @Autowired
    private OrderRepository repository;

    @Test
    void testOr1_findByShippedDateIsNull() {
        // 1. Cerco gli ordini non ancora spediti (shippedDate = null)
        List<Order> result = repository.findByShippedDateIsNull();

        // 2. Solo -9101 ha shippedDate null; -9102 e -9103 sono già stati spediti
        assertThat(result)
                .extracting(Order::getId)
                .contains(-9101)
                .doesNotContain(-9102, -9103);
    }

    @Test
    void testOr2_findByOrderDateInInterval() {
        // 1. Definisco l'intervallo [10 maggio 00:00, 11 maggio 00:00) -> inizio INCLUSO, fine ESCLUSA
        LocalDateTime start = LocalDateTime.of(2025, 5, 10, 0, 0);
        LocalDateTime end = LocalDateTime.of(2025, 5, 11, 0, 0);

        // 2. Eseguo la ricerca ordinata per orderDate e id crescenti
        List<Order> result = repository.findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc(start, end);

        // 3. Deve trovare -9101 (ore 10:00) e -9102 (ore 23:00) in questo ordine,
        //    escludendo -9103 che è esattamente alla mezzanotte dell'11 maggio (end escluso)
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(-9101);
        assertThat(result.get(1).getId()).isEqualTo(-9102);
    }

    @Test
    void testOr3_findByCustomerCountry() {
        // 1. Cerco gli ordini dei clienti residenti in "__OR_COUNTRY__" (sia derivata sia JPQL)
        List<Order> derivata = repository.findByCustomerCountry("__OR_COUNTRY__");
        List<Order> jpql = repository.findByCustomerCountryJpql("__OR_COUNTRY__");

        // 2. Entrambe devono trovare -9101 e -9102, escludendo -9103 (che ha custid = null)
        assertThat(derivata)
                .extracting(Order::getId)
                .containsExactlyInAnyOrder(-9101, -9102);

        assertThat(jpql)
                .extracting(Order::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    void testOr4_findShippedAfterRequiredDate() {
        // 1. Cerco gli ordini spediti STRETTAMENTE dopo la data richiesta (shippedDate > requiredDate)
        List<Order> result = repository.findShippedAfterRequiredDate();

        // 2. Solo -9102 (spedito il 16 maggio, richiesto per il 15) è in ritardo.
        //    -9101 non è spedito (null) e -9103 è spedito esattamente il 15 maggio (non > requiredDate)
        assertThat(result)
                .extracting(Order::getId)
                .contains(-9102)
                .doesNotContain(-9101, -9103);
    }

    @Test
    void testOr5_findByShipCountrySlice() {
        // 1. Chiedo una Slice di 2 elementi ordinata per id crescente per destinazione "__OR_DEST__"
        Pageable richiesta = PageRequest.of(0, 2, Sort.by("id"));
        Slice<Order> slice = repository.findByShipCountry("__OR_DEST__", richiesta);

        // 2. Nel DB ci sono 3 ordini con "__OR_DEST__" (-9103, -9102, -9101 in ordine di ID crescente):
        //    la prima slice contiene i primi 2 (-9103 e -9102) e hasNext() è true perché ce n'è un terzo
        assertThat(slice.getContent()).hasSize(2);
        assertThat(slice.getContent().get(0).getId()).isEqualTo(-9103);
        assertThat(slice.getContent().get(1).getId()).isEqualTo(-9102);
        assertThat(slice.hasNext()).isTrue();
    }

    @Test
    void testOr6_findByCustomerCountryAndEmployeeManagerId() {
        // 1. Cerco gli ordini con cliente in "__OR_COUNTRY__" e dipendente il cui manager ha id -9101
        Pageable richiesta = PageRequest.of(0, 5, Sort.by("id"));
        Page<Order> page = repository.findByCustomerCountryAndEmployeeManagerId("__OR_COUNTRY__", -9101, richiesta);

        // 2. Gli ordini -9102 e -9101 soddisfano entrambe le condizioni (ordinati per id crescente)
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent().get(0).getId()).isEqualTo(-9102);
        assertThat(page.getContent().get(1).getId()).isEqualTo(-9101);
    }

    @Test
    void testOr7_findOrdersWithFreightAboveCustomerAverage() {
        // 1. Cerco gli ordini con costo di trasporto (freight) maggiore della media dello stesso cliente.
        //    Per il cliente -9101 la media è (10.00 + 50.00) / 2 = 30.00
        List<Order> result = repository.findOrdersWithFreightAboveCustomerAverage();

        // 2. Solo -9102 (freight 50.00 > 30.00) supera la media; -9101 (10.00) e -9103 (senza cliente) sono esclusi
        assertThat(result)
                .extracting(Order::getId)
                .contains(-9102)
                .doesNotContain(-9101, -9103);
    }
}
