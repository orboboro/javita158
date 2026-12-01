package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Customer;
import org.generation.italy.javita158.repositories.company.projections.CustomerOrderSummary;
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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository repository;

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9101, '__CU1_A__', 'C1', 'T1', 'Addr1', 'City1', null, '__CU_COUNTRY__', '111'),
                (-9102, '__CU1_B__', 'C2', 'T2', 'Addr2', 'City2', null, '__CU_COUNTRY__', '222'),
                (-9103, '__CU1_C__', 'C3', 'T3', 'Addr3', 'City3', null, 'OtherCountry', '333');
            """)
    void testCu1_findByCountry() {
        // 1. Cerco tutti i clienti del paese "__CU_COUNTRY__"
        List<Customer> result = repository.findByCountry("__CU_COUNTRY__");

        // 2. Verifico di aver trovato esattamente 2 clienti (-9101 e -9102), escluso -9103
        assertThat(result).hasSize(2);
        assertThat(result)
                .extracting(Customer::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9201, '__CU2_NULL__',  'C1', 'T1', 'Addr1', 'City1', null,  'Italy', '111'),
                (-9202, '__CU2_EMPTY__', 'C2', 'T2', 'Addr2', 'City2', '',    'Italy', '222'),
                (-9203, '__CU2_VAL__',   'C3', 'T3', 'Addr3', 'City3', 'LAZ', 'Italy', '333');
            """)
    void testCu2_findByRegionIsNull() {
        // 1. Cerco i clienti che hanno region = null
        List<Customer> result = repository.findByRegionIsNull();

        // 2. Verifico che -9201 sia incluso, mentre la stringa vuota '' (-9202) e 'LAZ' (-9203) siano escluse
        assertThat(result)
                .extracting(Customer::getId)
                .contains(-9201)
                .doesNotContain(-9202, -9203);
    }

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9301, '__CU3_B__', 'C1', 'T1', 'Addr1', '__CU3_CITY__', null, '__CU3_COUNTRY__', '111'),
                (-9302, '__CU3_A__', 'C2', 'T2', 'Addr2', '__CU3_CITY__', null, '__CU3_COUNTRY__', '222'),
                (-9303, '__CU3_A__', 'C3', 'T3', 'Addr3', '__CU3_CITY__', null, '__CU3_COUNTRY__', '333'),
                (-9304, '__CU3_D__', 'C4', 'T4', 'Addr4', 'OtherCity',    null, '__CU3_COUNTRY__', '444');
            """)
    void testCu3_findByCountryAndCityOrdered() {
        // 1. Cerco clienti di un paese e città specifici, ordinati per companyName e poi id
        List<Customer> result = repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU3_COUNTRY__", "__CU3_CITY__");

        // 2. Verifico di averne trovati 3 (escluso -9304 di OtherCity)
        assertThat(result).hasSize(3);

        // 3. Verifico l'ordine esatto: prima __CU3_A__ (id -9303 poi -9302), infine __CU3_B__ (-9301)
        assertThat(result.get(0).getId()).isEqualTo(-9303);
        assertThat(result.get(1).getId()).isEqualTo(-9302);
        assertThat(result.get(2).getId()).isEqualTo(-9301);
    }

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9401, 'Super Market Roma', 'C1', 'T1', 'Addr1', 'City1', null, 'Italy', '111'),
                (-9402, 'MINI MARKET',       'C2', 'T2', 'Addr2', 'City2', null, 'Italy', '222'),
                (-9403, 'Negozio Alimentari','C3', 'T3', 'Addr3', 'City3', null, 'Italy', '333');
            """)
    void testCu4_findByCompanyNameContainingIgnoreCase() {
        // 1. Cerco "market" prima in minuscolo e poi in maiuscolo
        List<Customer> minuscolo = repository.findByCompanyNameContainingIgnoreCase("market");
        List<Customer> maiuscolo = repository.findByCompanyNameContainingIgnoreCase("MARKET");

        // 2. Entrambe le ricerche devono restituire i 2 clienti che contengono "market" nel nome
        assertThat(minuscolo).extracting(Customer::getId).containsExactlyInAnyOrder(-9401, -9402);
        assertThat(maiuscolo).extracting(Customer::getId).containsExactlyInAnyOrder(-9401, -9402);
    }

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9501, '__CU5_B__', 'C1', 'T1', 'Addr1', '__CU5_CITY__', null, '__CU5_COUNTRY__', '111'),
                (-9502, '__CU5_A__', 'C2', 'T2', 'Addr2', '__CU5_CITY__', null, '__CU5_COUNTRY__', '222');
            """)
    void testCu5_findByCountryAndCityJpql() {
        // 1. Eseguo sia la query derivata (CU3) sia la versione JPQL (CU5)
        List<Customer> derivata = repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU5_COUNTRY__", "__CU5_CITY__");
        List<Customer> jpql = repository.findByCountryAndCityJpql("__CU5_COUNTRY__", "__CU5_CITY__");

        // 2. Verifico che entrambe restituiscano la stessa sequenza esatta di ID (-9502 prima di -9501)
        assertThat(jpql).hasSize(2);
        assertThat(jpql.get(0).getId()).isEqualTo(derivata.get(0).getId());
        assertThat(jpql.get(1).getId()).isEqualTo(derivata.get(1).getId());
    }

    @Test
    @Sql(statements = """
            insert into customers (custid, companyname, contactname, contacttitle, address, city, region, country, phone) values
                (-9601, '__CU6_A__', 'C1', 'T1', 'Addr1', 'City1', null, '__CU6_COUNTRY__', '111'),
                (-9602, '__CU6_B__', 'C2', 'T2', 'Addr2', 'City2', null, '__CU6_COUNTRY__', '222'),
                (-9603, '__CU6_C__', 'C3', 'T3', 'Addr3', 'City3', null, '__CU6_COUNTRY__', '333');
            """)
    void testCu6_findByCountryPaginated() {
        // 1. Preparo la richiesta per la prima pagina (indice 0) da massimo 2 elementi, ordinata per companyName e id
        Pageable primaPaginaReq = PageRequest.of(0, 2, Sort.by("companyName", "id"));
        Page<Customer> pagina0 = repository.findByCountry("__CU6_COUNTRY__", primaPaginaReq);

        // 2. Verifico il contenuto della prima pagina (2 elementi su 3 totali, 2 pagine in tutto)
        assertThat(pagina0.getContent()).hasSize(2);
        assertThat(pagina0.getContent().get(0).getId()).isEqualTo(-9601);
        assertThat(pagina0.getContent().get(1).getId()).isEqualTo(-9602);
        assertThat(pagina0.getTotalElements()).isEqualTo(3);
        assertThat(pagina0.getTotalPages()).isEqualTo(2);

        // 3. Chiedo una pagina oltre la fine (pagina 5) e verifico che il contenuto sia vuoto
        Pageable paginaOltreReq = PageRequest.of(5, 2, Sort.by("companyName", "id"));
        Page<Customer> paginaOltre = repository.findByCountry("__CU6_COUNTRY__", paginaOltreReq);
        assertThat(paginaOltre.getContent()).isEmpty();
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
                (-9701, 'Emp', 'Test', 'Sales', 'Mr.', '1980-01-01 00:00:00', '2020-01-01 00:00:00', 'Addr', 'City', 'Country', '111');
            insert into shippers (shipperid, companyname, phone) values
                (-9701, 'Ship', '111');
            insert into customers (custid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9701, '__CU7_CON_ORD__',   'C1', 'T1', 'Addr1', 'City', 'Country', '111'),
                (-9702, '__CU7_SENZA_ORD__', 'C2', 'T2', 'Addr2', 'City', 'Country', '222');
            insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
                (-9701, -9701, -9701, '2023-01-01 00:00:00', '2023-01-10 00:00:00', -9701, 10.0, 'S', 'A', 'C', 'Country');
            """)
    void testCu7_findCustomersWithoutOrders() {
        // 1. Cerco i clienti che non hanno mai fatto un ordine
        List<Customer> result = repository.findCustomersWithoutOrders();

        // 2. Verifico che il cliente senza ordini (-9702) sia presente e quello con ordini (-9701) sia escluso
        assertThat(result)
                .extracting(Customer::getId)
                .contains(-9702)
                .doesNotContain(-9701);
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
                (-9801, 'Emp', 'Test', 'Sales', 'Mr.', '1980-01-01 00:00:00', '2020-01-01 00:00:00', 'Addr', 'City', 'Country', '111');
            insert into shippers (shipperid, companyname, phone) values
                (-9801, 'Ship', '111');
            insert into customers (custid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9801, 'CU8_OMONIMO', 'C1', 'T1', 'Addr1', 'City', 'Country', '111'),
                (-9802, 'CU8_OMONIMO', 'C2', 'T2', 'Addr2', 'City', 'Country', '222');
            insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
                (-9801, -9801, -9801, '2023-01-01 00:00:00', '2023-01-10 00:00:00', -9801, 10.0, 'S', 'A', 'C', 'Country'),
                (-9802, -9801, -9801, '2023-01-02 00:00:00', '2023-01-10 00:00:00', -9801, 10.0, 'S', 'A', 'C', 'Country'),
                (-9803, -9802, -9801, '2023-01-03 00:00:00', '2023-01-10 00:00:00', -9801, 10.0, 'S', 'A', 'C', 'Country'),
                (-9804, null,  -9801, '2023-01-04 00:00:00', '2023-01-10 00:00:00', -9801, 10.0, 'S', 'A', 'C', 'Country');
            """)
    void testCu8_findCustomerOrderSummaries() {
        // 1. Chiedo il riepilogo dei clienti con almeno 1 ordine
        List<CustomerOrderSummary> tutti = repository.findCustomerOrderSummaries(1L);

        // 2. Filtro con un semplice ciclo for solo i nostri clienti di test (con ID negativo)
        List<CustomerOrderSummary> mieiClienti = new ArrayList<>();
        for (CustomerOrderSummary riga : tutti) {
            if (riga.getCustomerId() < 0) {
                mieiClienti.add(riga);
            }
        }

        // 3. Verifico che i due clienti omonimi (-9801 e -9802) NON siano stati fusi insieme
    //    e che siano ordinati per numero di ordini decrescente (prima chi ha 2 ordini, poi chi ne ha 1)
        assertThat(mieiClienti).hasSize(2);
        assertThat(mieiClienti.get(0).getCustomerId()).isEqualTo(-9801);
        assertThat(mieiClienti.get(0).getOrderCount()).isEqualTo(2L);
        assertThat(mieiClienti.get(1).getCustomerId()).isEqualTo(-9802);
        assertThat(mieiClienti.get(1).getOrderCount()).isEqualTo(1L);
    }
}