package org.generation.italy.javita158.repositories.company;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.junit.jupiter.api.Assertions.*;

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

	@Test
	void findByQuantityGreaterThanEqual() {
		// 999  -> (-9801,-9801), (-9801,-9802), (-9802,-9803)   confine incluso; NON qty 500
		// 1000 -> (-9801,-9801)
		// 1001 -> lista vuota (nessun dettaglio reale supera 130)
	}

	@Test
	void findByOrderId() {
		// -9801 -> 3 dettagli, prodotti -9801, -9802, -9803
		// -9803 -> lista vuota (l'ordine esiste ma non ha dettagli)
		// -9899 -> lista vuota (l'ordine non esiste)
	}

	@Test
	void findByProductCategoryName() {
		// "__OD_BEV"  -> [(-9802,-9801), (-9801,-9802), (-9801,-9801)]
		//   ordine per order.id e poi product.id: -9802 viene PRIMA di -9801 (id negativi)
		// "__OD_FOOD" -> [(-9802,-9803), (-9801,-9803)]   (-9804 mai ordinato: nessun dettaglio)
	}

	@Test
	void getOrderAmountFromOrderId() {
		// Confrontare con isEqualByComparingTo / compareTo (la scala del BigDecimal può variare).
		// -9801 -> 24985    = 10*1000 + 20*999*0.75 + 5*1*0   (sconto 100%: la riga vale 0)
		//          con il prezzo ATTUALE del prodotto -9801 (99.00) il risultato sarebbe diverso
		// -9802 -> 10395    = 12*500*0.9 + 5*999
		// -9803 -> 0        (ordine senza dettagli: COALESCE)
		// -9899 -> 0        (ordine inesistente)
	}

	@Test
	void findProductsWithTotalQuantityAtLeast() {
		// Filtrare productId -9804..-9801 (anche i prodotti reali arrivano a 1577 pezzi).
		// 999  -> (-9801, 1500), (-9803, 1000), (-9802, 999)
		// 1000 -> (-9801, 1500), (-9803, 1000)   confine incluso
		//   -9803 ha 2 righe ma 1000 pezzi: SUM(quantity) != COUNT
		// 1501 -> nessuna riga di prova
		// -9804 (mai ordinato) non compare mai
	}
}
