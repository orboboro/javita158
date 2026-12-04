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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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

	/** true se l'id appartiene agli ordini inseriti da @Sql (-9707..-9701). */
	private static boolean isFixture(Integer id) {
		return id >= -9707 && id <= -9701;
	}

	private static List<Integer> ids(List<Order> orders) {
		return orders.stream().map(Order::getId).toList();
	}

	@Test
	void findByShippedDateIsNull() {
		assertThat(repository.findByShippedDateIsNull())
				.extracting(Order::getId)
				.filteredOn(OrderRepositoryTest::isFixture)
				.containsExactlyInAnyOrder(-9704, -9706);
	}

	@Test
	void findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc() {
		// [1990-01-01 00:00, 1990-01-02 00:00): un giorno intero.
		var start = LocalDateTime.of(1990, 1, 1, 0, 0);
		var end = LocalDateTime.of(1990, 1, 2, 0, 0);

		var result = repository.findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc(start, end);

		// -9701 alle 00:00:00 esatte: INCLUSO. -9702 alle 23:59:59: incluso.
		// NON -9703 (esattamente su end, escluso), NON -9704 (un secondo prima di start).
		assertThat(result)
				.extracting(Order::getId)
				.containsExactly(-9701, -9706, -9705, -9702);
	}

	@Test
	void findByOrderDateRangeIsEmptyWhenStartEqualsEnd() {
		var instant = LocalDateTime.of(1990, 1, 1, 0, 0);

		// [t, t) non contiene nulla, nemmeno l'ordine -9701 che cade esattamente su t.
		assertThat(repository.findByOrderDateGreaterThanEqualAndOrderDateLessThanOrderByOrderDateAscIdAsc(instant, instant))
				.isEmpty();
	}

	@Test
	void findByCustomerCountry() {
		// Conta il paese del CLIENTE: -9701 è spedito in FRA, ma il cliente è italiano.
		assertThat(repository.findByCustomerCountry("__OR_ITA"))
				.extracting(Order::getId)
				.containsExactlyInAnyOrder(-9701, -9702, -9703);

		// NON -9701 anche se ha shipCountry "__OR_FRA". -9705 (senza cliente) mai presente.
		assertThat(repository.findByCustomerCountry("__OR_FRA"))
				.extracting(Order::getId)
				.containsExactlyInAnyOrder(-9704, -9706);
	}

	@Test
	void findByCustomerCountryJPQL() {
		for (String country : List.of("__OR_ITA", "__OR_FRA")) {
			assertThat(ids(repository.findByCustomerCountryJPQL(country)))
					.as("paese %s", country)
					.containsExactlyInAnyOrderElementsOf(ids(repository.findByCustomerCountry(country)));
		}
	}

	@Test
	void findLateShippedOrders() {
		// -9703: in ritardo di un solo secondo. -9705: in ritardo e senza cliente (incluso).
		// NON -9702: spedito ESATTAMENTE alla requiredDate. NON -9704, -9706: non spediti.
		assertThat(repository.findLateShippedOrders())
				.extracting(Order::getId)
				.filteredOn(OrderRepositoryTest::isFixture)
				.containsExactly(-9705, -9703);
	}

	@Test
	void findByShipCountry() {
		var sort = Sort.by("id");

		var slice0 = repository.findByShipCountry("__OR_ITA", PageRequest.of(0, 2, sort));
		var slice1 = repository.findByShipCountry("__OR_ITA", PageRequest.of(1, 2, sort));
		var slice2 = repository.findByShipCountry("__OR_ITA", PageRequest.of(2, 2, sort));

		// -9704 non è ancora spedito, ma ha già una destinazione: va incluso.
		assertThat(slice0.getContent()).extracting(Order::getId).containsExactly(-9705, -9704);
		assertThat(slice0.hasNext()).isTrue();

		// Ultima pagina PIENA: Slice ha chiesto un elemento in più, non l'ha trovato -> hasNext false.
		assertThat(slice1.getContent()).extracting(Order::getId).containsExactly(-9703, -9702);
		assertThat(slice1.hasNext()).isFalse();

		assertThat(slice2.getContent()).isEmpty();
	}

	@Test
	void findByCustomerCountryAndManagerId() {
		var pageable = PageRequest.of(0, 10, Sort.by("id"));

		// Il dipendente -9702 ha manager -9701. NON -9703: il suo dipendente ha manager -9702.
		var page = repository.findByCustomerCountryAndManagerId("__OR_ITA", -9701, pageable);
		assertThat(page.getContent()).extracting(Order::getId).containsExactly(-9702, -9701);
		assertThat(page.getTotalElements()).isEqualTo(2);

		assertThat(repository.findByCustomerCountryAndManagerId("__OR_ITA", -9702, pageable).getContent())
				.extracting(Order::getId)
				.containsExactly(-9703);

		// NON -9706: il suo dipendente (-9701) non ha manager.
		assertThat(repository.findByCustomerCountryAndManagerId("__OR_FRA", -9701, pageable).getContent())
				.extracting(Order::getId)
				.containsExactly(-9704);

		// Nessuno ha -9703 come manager.
		assertThat(repository.findByCustomerCountryAndManagerId("__OR_ITA", -9703, pageable).getContent())
				.isEmpty();
	}

	@Test
	void findOrdersWithFreightAboveCustomerAverage() {
		// Cliente -9701: 10, 20, 30 -> media 20 -> solo -9703.
		// Cliente -9702: 40, 40 -> media 40 -> nessuno (uguale alla media non basta).
		// Cliente -9703: un solo ordine -> non supera la propria media. -9705: senza cliente.
		assertThat(repository.findOrdersWithFreightAboveCustomerAverage())
				.extracting(Order::getId)
				.filteredOn(OrderRepositoryTest::isFixture)
				.containsExactly(-9703);
	}
}
