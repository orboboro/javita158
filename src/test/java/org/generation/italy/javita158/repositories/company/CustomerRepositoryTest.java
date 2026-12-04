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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Dati di prova (id -94xx, valori __CU_*):
 *
 *   cliente  companyName     città         paese      region   ordini
 *   -9401    __CU_B          __CU_ROMA     __CU_ITA   null     -9401, -9402, -9403  (3)
 *   -9402    __CU_A          __CU_ROMA     __CU_ITA   ''       -9404, -9405         (2)
 *   -9403    __CU_A          __CU_ROMA     __CU_ITA   'RM'     -9406, -9408         (2)
 *   -9404    __CU_ZETA       __CU_MILANO   __CU_ITA   null     nessuno
 *   -9405    X__cu_Zeta_X    __CU_ROMA     __CU_FRA   null     nessuno
 *   -9406    __CU_D          __CU_TORINO   __CU_ITA   'TO'     nessuno
 *   -9407    __CU_E          __CU_TORINO   __CU_ITA   'TO'     nessuno
 *   (null)   ordine -9407 senza cliente
 *
 * -9402 e -9403 hanno lo STESSO nome: servono per gli spareggi su id e per CU8.
 * Il database contiene anche clienti reali: dove serve, tenere solo gli id -9407..-9401.
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into customers (custid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9401, '__CU_B',       'Test', 'Owner', 'Via Test 1', '__CU_ROMA',   null, null, '__CU_ITA', '000', null),
			(-9402, '__CU_A',       'Test', 'Owner', 'Via Test 2', '__CU_ROMA',   '',   null, '__CU_ITA', '000', null),
			(-9403, '__CU_A',       'Test', 'Owner', 'Via Test 3', '__CU_ROMA',   'RM', null, '__CU_ITA', '000', null),
			(-9404, '__CU_ZETA',    'Test', 'Owner', 'Via Test 4', '__CU_MILANO', null, null, '__CU_ITA', '000', null),
			(-9405, 'X__cu_Zeta_X', 'Test', 'Owner', 'Via Test 5', '__CU_ROMA',   null, null, '__CU_FRA', '000', null),
			(-9406, '__CU_D',       'Test', 'Owner', 'Via Test 6', '__CU_TORINO', 'TO', null, '__CU_ITA', '000', null),
			(-9407, '__CU_E',       'Test', 'Owner', 'Via Test 7', '__CU_TORINO', 'TO', null, '__CU_ITA', '000', null);

		insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
			(-9490, '__CU_EMP', 'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', null);

		insert into shippers (shipperid, companyname, phone) values
			(-9490, '__CU_SHIPPER', '000');

		insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight,
		                    shipname, shipaddress, shipcity, shipregion, shippostalcode, shipcountry) values
			(-9401, -9401, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9402, -9401, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9403, -9401, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9404, -9402, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9405, -9402, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9406, -9403, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9407, null,  -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9408, -9403, -9490, '1990-01-01', '1990-01-10', '1990-01-05', -9490, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy');
		""")
class CustomerRepositoryTest {

	@Autowired
	private CustomerRepository repository;

	/** true se l'id appartiene ai clienti inseriti da @Sql (-9407..-9401). */
	private static boolean isFixture(Integer id) {
		return id >= -9407 && id <= -9401;
	}

	@Test
	void findByCountry() {
		// ACT: il filtro usa un paese che esiste solo nei dati di prova.
		var result = repository.findByCountry("__CU_ITA");

		// ASSERT: tutti e soli i 6 clienti italiani. Nessun ORDER BY: confronto senza ordine.
		// -9405 (__CU_FRA) non deve esserci.
		assertThat(result)
				.extracting(Customer::getId)
				.containsExactlyInAnyOrder(-9401, -9402, -9403, -9404, -9406, -9407);
	}

	@Test
	void findByCountryReturnsAnEmptyListWhenCountryDoesNotExist() {
		assertThat(repository.findByCountry("__CU_NESSUNO")).isEmpty();
	}

	@Test
	void findByRegionIsNull() {
		// ACT: anche molti clienti reali hanno region null, quindi il risultato è "sporco".
		var result = repository.findByRegionIsNull();

		// ASSERT: teniamo solo i nostri clienti, poi verifichiamo.
		// -9402 ha region '' (stringa vuota): per SQL NON è null, quindi deve mancare.
		assertThat(result)
				.extracting(Customer::getId)
				.filteredOn(CustomerRepositoryTest::isFixture)
				.containsExactlyInAnyOrder(-9401, -9404, -9405);
	}

	@Test
	void findByCountryAndCityOrderByCompanyNameAscIdAsc() {
		// ACT
		var result = repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU_ITA", "__CU_ROMA");

		// ASSERT: qui l'ordine è richiesto, quindi containsExactly.
		// -9403 e -9402 si chiamano entrambi "__CU_A": a parità di nome vince l'id più piccolo.
		// Poi "__CU_B" (-9401). Esclusi -9404 (altra città) e -9405 (altro paese).
		assertThat(result)
				.extracting(Customer::getId)
				.containsExactly(-9403, -9402, -9401);
	}

	@Test
	void findByCountryAndCityRequiresBothConditions() {
		// Esiste un cliente FRA (-9405) e uno di MILANO (-9404), ma nessuno li ha ENTRAMBI.
		assertThat(repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU_FRA", "__CU_MILANO"))
				.isEmpty();
	}

	@Test
	void findByCompanyNameContainingIgnoreCase() {
		// La stessa parola scritta in tre modi diversi deve dare lo stesso risultato.
		for (String text : List.of("__cu_zeta", "__CU_ZETA", "__Cu_ZeTa")) {
			var result = repository.findByCompanyNameContainingIgnoreCase(text);

			// -9404 inizia con il testo, -9405 lo contiene in mezzo ("X__cu_Zeta_X").
			assertThat(result)
					.as("ricerca con '%s'", text)
					.extracting(Customer::getId)
					.containsExactlyInAnyOrder(-9404, -9405);
		}
	}

	@Test
	void findByCountryAndCityOrderByCompanyNameAscIdAscJPQL() {
		// ACT: chiamiamo entrambe le versioni con gli stessi parametri.
		var derived = repository.findByCountryAndCityOrderByCompanyNameAscIdAsc("__CU_ITA", "__CU_ROMA");
		var jpql = repository.findByCountryAndCityOrderByCompanyNameAscIdAscJPQL("__CU_ITA", "__CU_ROMA");

		// ASSERT: la JPQL dà lo stesso risultato atteso...
		assertThat(jpql)
				.extracting(Customer::getId)
				.containsExactly(-9403, -9402, -9401);
		// ...e la stessa SEQUENZA della derivata (l'ordine è parte del requisito).
		assertThat(jpql)
				.extracting(Customer::getId)
				.containsExactlyElementsOf(derived.stream().map(Customer::getId).toList());
	}

	@Test
	void findByCountryPageable() {
		// ARRANGE: pagine da 5, ordinate per nome e poi id (ordine stabile).
		var sort = Sort.by("companyName", "id");

		// ACT
		var page0 = repository.findByCountry("__CU_ITA", PageRequest.of(0, 5, sort));
		var page1 = repository.findByCountry("__CU_ITA", PageRequest.of(1, 5, sort));
		var page2 = repository.findByCountry("__CU_ITA", PageRequest.of(2, 5, sort));

		// ASSERT pagina 0: piena (5 elementi) ma il totale della ricerca è 6.
		assertThat(page0.getContent())
				.extracting(Customer::getId)
				.containsExactly(-9403, -9402, -9401, -9406, -9407);
		assertThat(page0.getNumberOfElements()).isEqualTo(5);
		assertThat(page0.getTotalElements()).isEqualTo(6);
		assertThat(page0.getTotalPages()).isEqualTo(2);
		assertThat(page0.hasNext()).isTrue();

		// ASSERT pagina 1: l'ultima, con l'unico elemento rimasto ("__CU_ZETA").
		assertThat(page1.getContent())
				.extracting(Customer::getId)
				.containsExactly(-9404);
		assertThat(page1.hasNext()).isFalse();

		// ASSERT pagina 2: oltre la fine. Nessun errore: contenuto vuoto, totale invariato.
		assertThat(page2.getContent()).isEmpty();
		assertThat(page2.getTotalElements()).isEqualTo(6);
	}

	@Test
	void findCustomersWithoutOrders() {
		// ACT
		var result = repository.findCustomersWithoutOrders();

		// ASSERT: fra i nostri clienti, solo quelli senza ordini, in ordine di id.
		// L'ordine -9407 non ha cliente: non deve "salvare" nessuno dalla lista.
		assertThat(result)
				.extracting(Customer::getId)
				.filteredOn(CustomerRepositoryTest::isFixture)
				.containsExactly(-9407, -9406, -9405, -9404);
	}

	@Test
	void findCustomersWithMinimumNOrders() {
		// ACT
		var result = repository.findCustomersWithMinimumNOrders(1);

		// ASSERT: conteggio decrescente; a parità (2 ordini) vince l'id più piccolo.
		// -9402 e -9403 hanno lo stesso nome ma sono DUE righe: si raggruppa anche per id.
		assertThat(result)
				.filteredOn(row -> isFixture(row.getCustomerId()))
				.extracting(CustomerOrderSummary::getCustomerId,
						CustomerOrderSummary::getCompanyName,
						CustomerOrderSummary::getOrderCount)
				.containsExactly(
						tuple(-9401, "__CU_B", 3L),
						tuple(-9403, "__CU_A", 2L),
						tuple(-9402, "__CU_A", 2L));
	}

	@Test
	void findCustomersWithMinimumNOrdersRespectsTheBoundary() {
		// 2: confine INCLUSO (>=), i clienti con esattamente 2 ordini restano.
		assertThat(repository.findCustomersWithMinimumNOrders(2))
				.extracting(CustomerOrderSummary::getCustomerId)
				.filteredOn(CustomerRepositoryTest::isFixture)
				.containsExactly(-9401, -9403, -9402);

		// 3: resta solo -9401.
		assertThat(repository.findCustomersWithMinimumNOrders(3))
				.extracting(CustomerOrderSummary::getCustomerId)
				.filteredOn(CustomerRepositoryTest::isFixture)
				.containsExactly(-9401);

		// 4: nessuno dei nostri clienti.
		assertThat(repository.findCustomersWithMinimumNOrders(4))
				.extracting(CustomerOrderSummary::getCustomerId)
				.filteredOn(CustomerRepositoryTest::isFixture)
				.isEmpty();
	}
}
