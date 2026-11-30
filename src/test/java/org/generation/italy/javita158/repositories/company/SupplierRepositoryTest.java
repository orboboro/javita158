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
                (-9102, '__SU1_B__', 'Luigi', 'Sales', 'Via Roma 2', 'OtherCity', 'Italy', '222');
            """)
    void su1_findByCityReturnsMatchingSuppliers() {
        var result = repository.findByCity("__SU1_CITY__");

        assertThat(result)
                .extracting(Supplier::getId)
                .containsExactly(-9101);
    }

    @Test
    @Sql(statements = """
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9201, '__SU2_A__', 'Mario', 'Sales', 'Via 1', 'City1', '__SU2_C1__', '111'),
                (-9202, '__SU2_B__', 'Luigi', 'Sales', 'Via 2', 'City2', '__SU2_C2__', '222'),
                (-9203, '__SU2_C__', 'Anna', 'Sales', 'Via 3', 'City3', '__SU2_C3__', '333');
            """)
    void su2_su3_su4_countryInAndCountWorkCorrectly() {
        var countries = List.of("__SU2_C1__", "__SU2_C2__");

        var derived = repository.findByCountryIn(countries);
        assertThat(derived).extracting(Supplier::getId).containsExactlyInAnyOrder(-9201, -9202);

        var jpql = repository.findByCountryInJpql(countries);
        assertThat(jpql).extracting(Supplier::getId).containsExactlyInAnyOrder(-9201, -9202);

        assertThat(repository.countByCountry("__SU2_C1__")).isEqualTo(1L);
    }

    @Test
    @Sql(statements = """
            insert into categories (categoryid, categoryname, description) values
                (-9501, '__SU5_CAT__', 'Desc');
            insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
                (-9501, '__SU5_OK__', 'Mario', 'Sales', 'Via 1', 'City', 'Italy', '111'),
                (-9502, '__SU5_DISC__', 'Luigi', 'Sales', 'Via 2', 'City', 'Italy', '222'),
                (-9503, '__SU5_CHEAP__', 'Anna', 'Sales', 'Via 3', 'City', 'Italy', '222');
            insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
                (-9501, 'Prod1', -9501, -9501, 50.00, 0),
                (-9502, 'Prod2', -9501, -9501, 60.00, 0),
                (-9503, 'Prod3', -9502, -9501, 90.00, 1),
                (-9504, 'Prod4', -9503, -9501, 10.00, 0);
            """)
    void su5_findSuppliersWithActiveProductsAbovePriceReturnsDistinctSuppliers() {
        var result = repository.findSuppliersWithActiveProductsAbovePrice(new BigDecimal("25.00"));

        assertThat(result)
                .extracting(Supplier::getId)
                .containsExactly(-9501);
    }
}
