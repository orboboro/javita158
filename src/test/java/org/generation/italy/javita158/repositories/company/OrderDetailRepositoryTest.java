package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.repositories.company.projections.ProductSalesSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__OD_CAT__', 'Desc');
        insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
            (-9101, 'Sup', 'C', 'T', 'A', 'C', 'Country', '111');
        insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
            (-9101, '__OD_PROD1__', -9101, -9101, 99.00, 0),
            (-9102, '__OD_PROD2__', -9101, -9101, 50.00, 0);
        insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
            (-9101, 'Emp', 'E', 'Rep', 'Mr.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'A', 'C', 'Country', '111');
        insert into shippers (shipperid, companyname, phone) values
            (-9101, 'Ship', '111');
        insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
            (-9101, null, -9101, '2025-05-10 00:00:00', '2025-05-15 00:00:00', -9101, 10.00, 'S', 'A', 'C', 'Country');
        insert into orderdetails (orderid, productid, unitprice, qty, discount) values
            (-9101, -9101, 10.00, 5, 0.100),
            (-9101, -9102, 20.00, 2, 0.000);
        """)
class OrderDetailRepositoryTest {

    @Autowired
    private OrderDetailRepository repository;

    @Test
    void od1_to_od5_allOrderDetailQueries() {
        // OD1: quantity >= 5
        assertThat(repository.findByQuantityGreaterThanEqual(5))
                .extracting(od -> od.getProduct().getId())
                .contains(-9101)
                .doesNotContain(-9102);

        // OD2: findByOrderId
        assertThat(repository.findByOrderId(-9101))
                .hasSize(2)
                .extracting(od -> od.getProduct().getId())
                .containsExactlyInAnyOrder(-9101, -9102);

        // OD3: findByProductCategoryName ordinato per order.id, product.id
        assertThat(repository.findByProductCategoryName("__OD_CAT__"))
                .extracting(od -> od.getProduct().getId())
                .containsExactly(-9101, -9102);

        // OD4: Totale ordine storico = (10 * 5 * 0.9) + (20 * 2 * 1.0) = 45 + 40 = 85.00
        assertThat(repository.calculateOrderTotal(-9101))
                .isEqualByComparingTo(new BigDecimal("85.00"));
        assertThat(repository.calculateOrderTotal(-999999))
                .isEqualByComparingTo(BigDecimal.ZERO);

        // OD5: Somma quantità per prodotto >= 5 (solo -9101 con qty 5)
        var sales = repository.findProductSalesWithMinimumQuantity(5L);
        assertThat(sales)
                .filteredOn(s -> s.getProductId() < 0)
                .extracting(ProductSalesSummary::getProductId, ProductSalesSummary::getTotalQuantity)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(-9101, 5L));

    }
}
