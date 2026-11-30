package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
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
    void or1_to_or7_allOrderQueries() {
        // OR1: shippedDate null (-9101)
        assertThat(repository.findByShippedDateIsNull())
                .extracting(Order::getId)
                .contains(-9101)
                .doesNotContain(-9102, -9103);

        // OR2: [2025-05-10 00:00, 2025-05-11 00:00)
        var start = LocalDateTime.of(2025, 5, 10, 0, 0);
        var end = LocalDateTime.of(2025, 5, 11, 0, 0);
        assertThat(repository.findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc(start, end))
                .extracting(Order::getId)
                .containsExactly(-9101, -9102);

        // OR3: customer.country
        assertThat(repository.findByCustomerCountry("__OR_COUNTRY__"))
                .extracting(Order::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
        assertThat(repository.findByCustomerCountryJpql("__OR_COUNTRY__"))
                .extracting(Order::getId)
                .containsExactlyInAnyOrder(-9101, -9102);

        // OR4: spediti strettamente dopo requiredDate
        assertThat(repository.findShippedAfterRequiredDate())
                .extracting(Order::getId)
                .contains(-9102)
                .doesNotContain(-9101, -9103);

        // OR5: Slice su shipCountry
        var slice = repository.findByShipCountry("__OR_DEST__", PageRequest.of(0, 2, Sort.by("id")));
        assertThat(slice.getContent()).extracting(Order::getId).containsExactly(-9103, -9102);
        assertThat(slice.hasNext()).isTrue();

        // OR6: Page su customer.country e managerId
        var page = repository.findByCustomerCountryAndEmployeeManagerId("__OR_COUNTRY__", -9101, PageRequest.of(0, 5, Sort.by("id")));
        assertThat(page.getContent()).extracting(Order::getId).containsExactly(-9102, -9101);

        // OR7: freight > media del cliente
        assertThat(repository.findOrdersWithFreightAboveCustomerAverage())
                .extracting(Order::getId)
                .contains(-9102)
                .doesNotContain(-9101, -9103);
    }
}
