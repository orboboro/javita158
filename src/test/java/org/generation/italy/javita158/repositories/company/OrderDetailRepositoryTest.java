package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.repositories.company.projections.ProductSalesSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Dati di prova (id -98xx). Nel database reale qty arriva al massimo a 130.
 *
 *   categorie: -9801 __OD_BEV   -9802 __OD_FOOD
 *   prodotti:  -9801 (BEV, prezzo ATTUALE 99.00)  -9802 (BEV)  -9803 (FOOD)  -9804 (FOOD, mai ordinato)
 *   ordini:    -9801, -9802, -9803 (senza dettagli)
 *
 *   ordine  prodotto  unitPrice (storico)  qty   discount
 *   -9801   -9801     10.00                1000  0
 *   -9801   -9802     20.00                 999  0.25
 *   -9801   -9803      5.00                   1  1      (sconto del 100%)
 *   -9802   -9801     12.00                 500  0.1
 *   -9802   -9803      5.00                 999  0
 *
 * La chiave di un dettaglio è new OrderDetailId(orderId, productId).
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into categories (categoryid, categoryname, description) values
			(-9801, '__OD_BEV',  'Categoria di prova'),
			(-9802, '__OD_FOOD', 'Categoria di prova');

		insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9801, '__OD_SUP', 'Test', 'Owner', 'Via Test', 'Roma', null, null, 'Italy', '000', null);

		insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
			(-9801, '__OD_P1', -9801, -9801, 99.00, 0),
			(-9802, '__OD_P2', -9801, -9801, 20.00, 0),
			(-9803, '__OD_P3', -9801, -9802,  5.00, 0),
			(-9804, '__OD_P4', -9801, -9802,  7.00, 0);

		insert into customers (custid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9801, '__OD_CUST', 'Test', 'Owner', 'Via Test', 'Roma', null, null, 'Italy', '000', null);

		insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
			(-9801, '__OD_EMP', 'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', null);

		insert into shippers (shipperid, companyname, phone) values
			(-9801, '__OD_SHIPPER', '000');

		insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight,
		                    shipname, shipaddress, shipcity, shipregion, shippostalcode, shipcountry) values
			(-9801, -9801, -9801, '1990-01-01', '1990-01-10', '1990-01-05', -9801, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9802, -9801, -9801, '1990-01-01', '1990-01-10', '1990-01-05', -9801, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9803, -9801, -9801, '1990-01-01', '1990-01-10', null,         -9801, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy');

		insert into orderdetails (orderid, productid, unitprice, qty, discount) values
			(-9801, -9801, 10.00, 1000, 0),
			(-9801, -9802, 20.00,  999, 0.25),
			(-9801, -9803,  5.00,    1, 1),
			(-9802, -9801, 12.00,  500, 0.1),
			(-9802, -9803,  5.00,  999, 0);
		""")
class OrderDetailRepositoryTest {

	@Autowired
	private OrderDetailRepository repository;

	/** true se il prodotto appartiene a quelli inseriti da @Sql (-9804..-9801). */
	private static boolean isFixtureProduct(Integer id) {
		return id >= -9804 && id <= -9801;
	}

	@Test
	void findByQuantityGreaterThanEqual() {
		// Ogni dettaglio è identificato da (orderId, productId): li estraiamo come coppie.
		// 999: confine incluso; NON la riga con qty 500.
		assertThat(repository.findByQuantityGreaterThanEqual(999))
				.extracting(od -> od.getId().getOrderId(), od -> od.getId().getProductId())
				.containsExactlyInAnyOrder(
						tuple(-9801, -9801),
						tuple(-9801, -9802),
						tuple(-9802, -9803));

		assertThat(repository.findByQuantityGreaterThanEqual(1000))
				.extracting(od -> od.getId().getOrderId(), od -> od.getId().getProductId())
				.containsExactly(tuple(-9801, -9801));

		// Nessun dettaglio reale supera 130: qui il risultato è davvero vuoto.
		assertThat(repository.findByQuantityGreaterThanEqual(1001)).isEmpty();
	}

	@Test
	void findByOrderId() {
		// Tutte le righe dell'ordine -9801, una per prodotto.
		assertThat(repository.findByOrderId(-9801))
				.extracting(od -> od.getId().getProductId())
				.containsExactlyInAnyOrder(-9801, -9802, -9803);

		// L'ordine esiste ma non ha dettagli / l'ordine non esiste: in entrambi i casi lista vuota.
		assertThat(repository.findByOrderId(-9803)).isEmpty();
		assertThat(repository.findByOrderId(-9899)).isEmpty();
	}

	@Test
	void findByProductCategoryName() {
		// Ordine per order.id e poi product.id: con id negativi, -9802 viene PRIMA di -9801.
		assertThat(repository.findByProductCategoryName("__OD_BEV"))
				.extracting(od -> od.getId().getOrderId(), od -> od.getId().getProductId())
				.containsExactly(
						tuple(-9802, -9801),
						tuple(-9801, -9802),
						tuple(-9801, -9801));

		// -9804 è della categoria FOOD ma non è mai stato ordinato: nessuna riga.
		assertThat(repository.findByProductCategoryName("__OD_FOOD"))
				.extracting(od -> od.getId().getOrderId(), od -> od.getId().getProductId())
				.containsExactly(
						tuple(-9802, -9803),
						tuple(-9801, -9803));
	}

	@Test
	void getOrderAmountFromOrderId() {
		// isEqualByComparingTo ignora la scala: 24985 e 24985.0000 sono lo stesso valore.
		// 10*1000 + 20*999*0.75 + 5*1*0 (sconto 100%). Con il prezzo ATTUALE (99) verrebbe altro.
		assertThat(repository.getOrderAmountFromOrderId(-9801)).isEqualByComparingTo("24985");

		// 12*500*0.9 + 5*999
		assertThat(repository.getOrderAmountFromOrderId(-9802)).isEqualByComparingTo("10395");
	}

	@Test
	void getOrderAmountFromOrderIdReturnsZeroWithoutDetails() {
		// COALESCE: zero, non null, sia per un ordine senza righe sia per un id inesistente.
		assertThat(repository.getOrderAmountFromOrderId(-9803)).isEqualByComparingTo("0");
		assertThat(repository.getOrderAmountFromOrderId(-9899)).isEqualByComparingTo("0");
	}

	@Test
	void findProductsWithTotalQuantityAtLeast() {
		// Quantità totale decrescente. -9803 ha 2 righe ma 1000 pezzi: SUM, non COUNT.
		assertThat(repository.findProductsWithTotalQuantityAtLeast(999))
				.filteredOn(row -> isFixtureProduct(row.getProductId()))
				.extracting(ProductSalesSummary::getProductId,
						ProductSalesSummary::getProductName,
						ProductSalesSummary::getTotalQuantity)
				.containsExactly(
						tuple(-9801, "__OD_P1", 1500L),
						tuple(-9803, "__OD_P3", 1000L),
						tuple(-9802, "__OD_P2", 999L));
	}

	@Test
	void findProductsWithTotalQuantityAtLeastRespectsTheBoundary() {
		// 1000: confine incluso, -9803 (esattamente 1000) resta; -9802 (999) esce.
		assertThat(repository.findProductsWithTotalQuantityAtLeast(1000))
				.extracting(ProductSalesSummary::getProductId)
				.filteredOn(OrderDetailRepositoryTest::isFixtureProduct)
				.containsExactly(-9801, -9803);

		// 1501: nessuno dei nostri prodotti. -9804 (mai ordinato) non compare mai.
		assertThat(repository.findProductsWithTotalQuantityAtLeast(1501))
				.extracting(ProductSalesSummary::getProductId)
				.filteredOn(OrderDetailRepositoryTest::isFixtureProduct)
				.isEmpty();
	}
}
