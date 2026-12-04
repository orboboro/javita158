package org.generation.italy.javita158.repositories.company;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dati di prova (id -97xx). Date nel 1990-1991: gli ordini reali sono del 2006-2008.
 *
 *   clienti:    -9701 paese __OR_ITA   -9702 paese __OR_FRA   -9703 paese __OR_ESP
 *   dipendenti: -9701 (nessun manager) -> -9702 (manager -9701) -> -9703 (manager -9702)
 *
 *   ordine  cliente  dip.   orderDate            requiredDate  shippedDate          freight  shipCountry
 *   -9701   -9701    -9702  1990-01-01 00:00:00  1990-01-10    1990-01-09             10     __OR_FRA
 *   -9702   -9701    -9702  1990-01-01 23:59:59  1990-01-10    1990-01-10 (= req.)    20     __OR_ITA
 *   -9703   -9701    -9703  1990-01-02 00:00:00  1990-01-10    1990-01-10 00:00:01    30     __OR_ITA
 *   -9704   -9702    -9702  1989-12-31 23:59:59  1990-01-10    null                   40     __OR_ITA
 *   -9705   null     -9702  1990-01-01 12:00:00  1990-01-10    1990-02-01           1000     __OR_ITA
 *   -9706   -9702    -9701  1990-01-01 08:00:00  1990-01-10    null                   40     __OR_FRA
 *   -9707   -9703    -9701  1991-01-01 00:00:00  1991-01-10    1991-01-05            500     __OR_ESP
 *
 * Attenzione: il cliente -9701 vive in ITA, ma l'ordine -9701 è spedito in FRA (customer.country != shipCountry).
 * Dove la query non filtra su valori __OR_*, tenere solo gli id -9707..-9701.
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into customers (custid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9701, '__OR_CUST_ITA', 'Test', 'Owner', 'Via Test 1', 'Roma',   null, null, '__OR_ITA', '000', null),
			(-9702, '__OR_CUST_FRA', 'Test', 'Owner', 'Via Test 2', 'Paris',  null, null, '__OR_FRA', '000', null),
			(-9703, '__OR_CUST_ESP', 'Test', 'Owner', 'Via Test 3', 'Madrid', null, null, '__OR_ESP', '000', null);

		insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
			(-9701, '__OR_BOSS', 'Test', 'Boss',  'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', null),
			(-9702, '__OR_MID',  'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', -9701),
			(-9703, '__OR_LOW',  'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', -9702);

		insert into shippers (shipperid, companyname, phone) values
			(-9701, '__OR_SHIPPER', '000');

		insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight,
		                    shipname, shipaddress, shipcity, shipregion, shippostalcode, shipcountry) values
			(-9701, -9701, -9702, '1990-01-01 00:00:00', '1990-01-10', '1990-01-09',          -9701,   10, 'Test', 'Via Test', 'X', null, null, '__OR_FRA'),
			(-9702, -9701, -9702, '1990-01-01 23:59:59', '1990-01-10', '1990-01-10',          -9701,   20, 'Test', 'Via Test', 'X', null, null, '__OR_ITA'),
			(-9703, -9701, -9703, '1990-01-02 00:00:00', '1990-01-10', '1990-01-10 00:00:01', -9701,   30, 'Test', 'Via Test', 'X', null, null, '__OR_ITA'),
			(-9704, -9702, -9702, '1989-12-31 23:59:59', '1990-01-10', null,                  -9701,   40, 'Test', 'Via Test', 'X', null, null, '__OR_ITA'),
			(-9705, null,  -9702, '1990-01-01 12:00:00', '1990-01-10', '1990-02-01',          -9701, 1000, 'Test', 'Via Test', 'X', null, null, '__OR_ITA'),
			(-9706, -9702, -9701, '1990-01-01 08:00:00', '1990-01-10', null,                  -9701,   40, 'Test', 'Via Test', 'X', null, null, '__OR_FRA'),
			(-9707, -9703, -9701, '1991-01-01 00:00:00', '1991-01-10', '1991-01-05',          -9701,  500, 'Test', 'Via Test', 'X', null, null, '__OR_ESP');
		""")
class OrderRepositoryTest {

	@Autowired
	private OrderRepository repository;

	@Test
	void findByShippedDateIsNull() {
		// Filtrare -9707..-9701: -9704, -9706
	}

	@Test
	void findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc() {
		// [1990-01-01T00:00, 1990-01-02T00:00) -> [-9701, -9706, -9705, -9702]
		//   -9701 alle 00:00:00 esatte: INCLUSO (start)
		//   -9702 alle 23:59:59: incluso (con end = 23:59:59 del giorno stesso sarebbe perso!)
		//   NON -9703: esattamente alla mezzanotte di end (escluso)
		//   NON -9704: un secondo prima di start
		// [1990-01-01T00:00, 1990-01-01T00:00) -> lista vuota (intervallo vuoto)
	}

	@Test
	void findByCustomerCountry() {
		// "__OR_ITA" -> -9701, -9702, -9703   (-9701 è spedito in FRA, ma conta il paese del CLIENTE)
		// "__OR_FRA" -> -9704, -9706          (NON -9701, che ha shipCountry __OR_FRA)
		// -9705 (senza cliente) non compare mai
	}

	@Test
	void findByCustomerCountryJPQL() {
		// Stessi casi della versione derivata: confrontare gli INSIEMI di id.
	}

	@Test
	void findLateShippedOrders() {
		// Filtrare -9707..-9701: [-9705, -9703]
		//   -9703: in ritardo di un solo secondo        -9705: in ritardo e senza cliente (va incluso)
		//   NON -9702: spedito ESATTAMENTE alla requiredDate
		//   NON -9704, -9706: non spediti (shippedDate null)
	}

	@Test
	void findByShipCountry() {
		// "__OR_ITA", PageRequest.of(p, 2, Sort.by("id"))
		//   pagina 0 -> [-9705, -9704], hasNext() true   (-9704 non è ancora spedito: va incluso)
		//   pagina 1 -> [-9703, -9702], hasNext() false  (ultima pagina PIENA: niente pagina successiva)
		//   pagina 2 -> vuota
		// "__OR_ESP" -> [-9707]  (shipCountry, non customer.country, anche se qui coincidono)
	}

	@Test
	void findByCustomerCountryAndManagerId() {
		// ("__OR_ITA", -9701), PageRequest.of(0, 10, Sort.by("id")) -> [-9702, -9701], totalElements 2
		//   NON -9703: il suo dipendente (-9703) ha manager -9702, non -9701 (solo manager DIRETTO)
		// ("__OR_ITA", -9702) -> [-9703]
		// ("__OR_FRA", -9701) -> [-9704]   (NON -9706: il suo dipendente -9701 non ha manager)
		// ("__OR_ITA", -9703) -> pagina vuota (nessuno ha -9703 come manager)
	}

	@Test
	void findOrdersWithFreightAboveCustomerAverage() {
		// Filtrare -9707..-9701: [-9703]
		//   cliente -9701: 10, 20, 30 -> media 20 -> solo -9703
		//   cliente -9702: 40, 40     -> media 40 -> nessuno (uguale alla media non basta)
		//   cliente -9703: un solo ordine (500) -> non supera la propria media
		//   NON -9705: freight altissimo ma senza cliente
	}
}
