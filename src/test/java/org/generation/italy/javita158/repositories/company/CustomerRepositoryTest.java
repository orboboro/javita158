package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Customer;
import org.generation.italy.javita158.repositories.company.projections.CustomerOrderSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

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
                (-9101, '__CU1_B__', 'C1', 'T1', 'Addr1', '__CU_CITY__', null, '__CU_COUNTRY__', '111'),
                (-9102, '__CU1_A__', 'C2', 'T2', 'Addr2', '__CU_CITY__', '', '__CU_COUNTRY__', '222'),
                (-9103, '__CU1_C__', 'C3', 'T3', 'Addr3', 'OtherCity', 'REG', '__CU_COUNTRY__', '333'),
                (-9104, '__CU1_D__', 'C4', 'T4', 'Addr4', '__CU_CITY__', null, 'OtherCountry', '444');
            """)
    void cu1_to_cu6_filtersPaginationAndJpql() {
        // CU1: findByCountry
        assertThat(repository.findByCountry("__CU_COUNTRY__"))
                .extracting(Customer::getId)
                .containsExactlyInAnyOrder(-9101, -9102, -9103);

        // CU2: findByRegionIsNull (stringa vuota '' non è null)
        assertThat(repository.findByRegionIsNull())
                .extracting(Customer::getId)
                .contains(-9101, -9104)
                .doesNotContain(-9102, -9103);

        // CU3 e CU5: Country + City ordinati per companyName ASC, id ASC
        var derived = repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU_COUNTRY__", "__CU_CITY__");
        var jpql = repository.findByCountryAndCityJpql("__CU_COUNTRY__", "__CU_CITY__");
        assertThat(derived).extracting(Customer::getId).containsExactly(-9102, -9101);
        assertThat(jpql).extracting(Customer::getId).containsExactly(-9102, -9101);

        // CU4: ContainingIgnoreCase
        assertThat(repository.findByCompanyNameContainingIgnoreCase("cu1_a"))
                .extracting(Customer::getId)
                .containsExactly(-9102);

        // CU6: Page<Customer>
        var page0 = repository.findByCountry("__CU_COUNTRY__", PageRequest.of(0, 2, Sort.by("companyName", "id")));
        assertThat(page0.getContent()).extracting(Customer::getId).containsExactly(-9102, -9101);
        assertThat(page0.getTotalElements()).isEqualTo(3);
        assertThat(page0.getTotalPages()).isEqualTo(2);

        var pageBeyond = repository.findByCountry("__CU_COUNTRY__", PageRequest.of(10, 2, Sort.by("companyName", "id")));
        assertThat(pageBeyond.getContent()).isEmpty();
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
                (-9701, 'Emp', 'Test', 'Sales', 'Mr.', '1980-01-01 00:00:00', '2020-01-01 00:00:00', 'Addr', 'City', 'Country', '111');
            insert into shippers (shipperid, companyname, phone) values
                (-9701, 'Ship', '111');
            insert into customers (custid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9701, '__CU_SAME__', 'C1', 'T1', 'Addr1', 'City', 'Country', '111'),
                (-9702, '__CU_SAME__', 'C2', 'T2', 'Addr2', 'City', 'Country', '222'),
                (-9703, '__CU_NO_ORD__', 'C3', 'T3', 'Addr3', 'City', 'Country', '333');
            insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
                (-9701, -9701, -9701, '2023-01-01 00:00:00', '2023-01-10 00:00:00', -9701, 10.0, 'S', 'A', 'C', 'Country'),
                (-9702, -9701, -9701, '2023-01-02 00:00:00', '2023-01-10 00:00:00', -9701, 10.0, 'S', 'A', 'C', 'Country'),
                (-9703, -9702, -9701, '2023-01-03 00:00:00', '2023-01-10 00:00:00', -9701, 10.0, 'S', 'A', 'C', 'Country'),
                (-9704, null,  -9701, '2023-01-04 00:00:00', '2023-01-10 00:00:00', -9701, 10.0, 'S', 'A', 'C', 'Country');
            """)
    void cu7_and_cu8_withoutOrdersAndOrderSummaries() {
        // CU7: clienti senza ordini (-9703)
        assertThat(repository.findCustomersWithoutOrders())
                .extracting(Customer::getId)
                .contains(-9703)
                .doesNotContain(-9701, -9702);

        // CU8: riepilogo con almeno 1 ordine (i due clienti omonimi -9701 e -9702 restano separati)
        var summaries = repository.findCustomerOrderSummaries(1L);
        assertThat(summaries)
                .filteredOn(s -> s.getCustomerId() < 0)
                .extracting(CustomerOrderSummary::getCustomerId, CustomerOrderSummary::getOrderCount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(-9701, 2L),
                        org.assertj.core.groups.Tuple.tuple(-9702, 1L)
                );

    }
}
