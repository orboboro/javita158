package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.OrderDetail;
import org.generation.italy.javita158.repositories.company.projections.ProductSalesSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
// Questo @Sql prepara i dati di base (categoria, fornitore, 2 prodotti, dipendente, corriere, 1 ordine e 2 righe d'ordine) prima di ogni test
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
    void testOd1_findByQuantityGreaterThanEqual() {
        // 1. Cerco le righe d'ordine con quantità >= 5
        List<OrderDetail> result = repository.findByQuantityGreaterThanEqual(5);

        // 2. Verifico che il prodotto -9101 (qty = 5) sia presente e -9102 (qty = 2) sia escluso
        assertThat(result)
                .extracting(od -> od.getProduct().getId())
                .contains(-9101)
                .doesNotContain(-9102);
    }

    @Test
    void testOd2_findByOrderId() {
        // 1. Cerco tutti i dettagli appartenenti all'ordine -9101
        List<OrderDetail> result = repository.findByOrderId(-9101);

        // 2. Verifico che l'ordine abbia esattamente 2 righe (-9101 e -9102)
        assertThat(result).hasSize(2);
        assertThat(result)
                .extracting(od -> od.getProduct().getId())
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    void testOd3_findByProductCategoryName() {
        // 1. Cerco le righe d'ordine i cui prodotti appartengono alla categoria "__OD_CAT__"
        List<OrderDetail> result = repository.findByProductCategoryName("__OD_CAT__");

        // 2. Verifico che siano 2 e ordinate per orderId (-9101) e poi productId (-9101 prima di -9102)
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getProduct().getId()).isEqualTo(-9101);
        assertThat(result.get(1).getProduct().getId()).isEqualTo(-9102);
    }

    @Test
    void testOd4_calculateOrderTotal() {
        // 1. Calcolo il totale dell'ordine -9101 usando il prezzo storico di orderdetails (non 99.00/50.00 di products):
        //    - Riga 1: 10.00 * 5 * (1 - 0.100) = 45.00
        //    - Riga 2: 20.00 * 2 * (1 - 0.000) = 40.00
        //    - Totale atteso: 85.00
        BigDecimal totale = repository.calculateOrderTotal(-9101);
        assertThat(totale).isEqualByComparingTo(new BigDecimal("85.00"));

        // 2. Calcolo il totale di un ordine inesistente (-999999): COALESCE deve restituire 0 invece di null
        BigDecimal totaleVuoto = repository.calculateOrderTotal(-999999);
        assertThat(totaleVuoto).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void testOd5_findProductSalesWithMinimumQuantity() {
        // 1. Chiedo i prodotti con almeno 5 pezzi ordinati in totale
        List<ProductSalesSummary> tutti = repository.findProductSalesWithMinimumQuantity(5L);

        // 2. Filtro con un semplice ciclo for solo i prodotti inseriti da questo test (con ID negativo)
        List<ProductSalesSummary> mieiProdotti = new ArrayList<>();
        for (ProductSalesSummary riga : tutti) {
            if (riga.getProductId() < 0) {
                mieiProdotti.add(riga);
            }
        }

        // 3. Verifico che solo -9101 (qty = 5) superi la soglia, mentre -9102 (qty = 2) sia escluso
        assertThat(mieiProdotti).hasSize(1);
        assertThat(mieiProdotti.get(0).getProductId()).isEqualTo(-9101);
        assertThat(mieiProdotti.get(0).getTotalQuantity()).isEqualTo(5L);
    }
}
