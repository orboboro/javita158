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

/**
 * Dati di prova (id -93xx, valori __SU_*):
 *
 *   fornitore  città          paese       prodotti (prezzo, discontinued)
 *   -9301      __SU_ROMA      __SU_ITA    -9301 (50.00, 0)  -> esattamente sulla soglia
 *   -9302      __SU_ROMA      __SU_ITA    -9302 (50.01, 0), -9303 (80.00, 0) -> due prodotti validi
 *   -9303      __su_roma      __SU_FRA    -9304 (999.00, 1) -> caro ma ritirato
 *   -9304      __SU_ROMA2     __SU_ESP    -9305 (10.00, 0)  -> troppo economico
 *   -9305      __SU_MILANO    __SU_ita    nessun prodotto
 *
 * Il database contiene anche fornitori reali: dove la query non filtra su valori __SU_*,
 * tenere solo gli id fra -9305 e -9301 prima di verificare.
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9301, '__SU_A', 'Test', 'Owner', 'Via Test 1', '__SU_ROMA',   null, null, '__SU_ITA', '000', null),
			(-9302, '__SU_B', 'Test', 'Owner', 'Via Test 2', '__SU_ROMA',   null, null, '__SU_ITA', '000', null),
			(-9303, '__SU_C', 'Test', 'Owner', 'Via Test 3', '__su_roma',   null, null, '__SU_FRA', '000', null),
			(-9304, '__SU_D', 'Test', 'Owner', 'Via Test 4', '__SU_ROMA2',  null, null, '__SU_ESP', '000', null),
			(-9305, '__SU_E', 'Test', 'Owner', 'Via Test 5', '__SU_MILANO', null, null, '__SU_ita', '000', null);

		insert into categories (categoryid, categoryname, description) values
			(-9390, '__SU_CAT', 'Categoria di prova');

		insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
			(-9301, '__SU_P1', -9301, -9390,  50.00, 0),
			(-9302, '__SU_P2', -9302, -9390,  50.01, 0),
			(-9303, '__SU_P3', -9302, -9390,  80.00, 0),
			(-9304, '__SU_P4', -9303, -9390, 999.00, 1),
			(-9305, '__SU_P5', -9304, -9390,  10.00, 0);
		""")
class SupplierRepositoryTest {

	@Autowired
	private SupplierRepository repository;

	/** true se l'id appartiene ai fornitori inseriti da @Sql (-9305..-9301). */
	private static boolean isFixture(Integer id) {
		return id >= -9305 && id <= -9301;
	}

	private static List<Integer> ids(List<Supplier> suppliers) {
		return suppliers.stream().map(Supplier::getId).toList();
	}

	@Test
	void findByCity() {
		// Confronto esatto: NON -9303 ("__su_roma" minuscolo), NON -9304 ("__SU_ROMA2" più lungo).
		assertThat(repository.findByCity("__SU_ROMA"))
				.extracting(Supplier::getId)
				.containsExactlyInAnyOrder(-9301, -9302);
	}

	@Test
	void findByCityReturnsAnEmptyListWhenCityDoesNotExist() {
		assertThat(repository.findByCity("__SU_NESSUNA")).isEmpty();
	}

	@Test
	void findByCountryIn() {
		// Fornitori di uno QUALSIASI dei paesi. NON -9305: "__SU_ita" differisce per maiuscole.
		assertThat(repository.findByCountryIn(List.of("__SU_ITA", "__SU_FRA")))
				.extracting(Supplier::getId)
				.containsExactlyInAnyOrder(-9301, -9302, -9303);

		// Un paese inesistente nella collezione non dà errore: semplicemente non trova nulla.
		assertThat(repository.findByCountryIn(List.of("__SU_ITA", "__SU_NESSUNO")))
				.extracting(Supplier::getId)
				.containsExactlyInAnyOrder(-9301, -9302);
	}

	@Test
	void findByCountryInDoesNotSplitACommaSeparatedString() {
		// Una sola stringa con la virgola è UN valore: nessun paese si chiama così.
		assertThat(repository.findByCountryIn(List.of("__SU_ITA,__SU_FRA"))).isEmpty();
	}

	@Test
	void countByCountry() {
		assertThat(repository.countByCountry("__SU_ITA")).isEqualTo(2);
		assertThat(repository.countByCountry("__SU_ita")).isEqualTo(1);
		assertThat(repository.countByCountry("__SU_NESSUNO")).isZero();
	}

	@Test
	void findByCountryInJPQL() {
		var countries = List.of("__SU_ITA", "__SU_FRA");

		var derived = repository.findByCountryIn(countries);
		var jpql = repository.findByCountryInJPQL(countries);

		// Stesso INSIEME di id della versione derivata (l'ordine non è un requisito).
		assertThat(ids(jpql))
				.containsExactlyInAnyOrder(-9301, -9302, -9303)
				.containsExactlyInAnyOrderElementsOf(ids(derived));
	}

	@Test
	void findSuppliersWithActiveProductPricedAbove() {
		// 50.00: -9301 è ESATTAMENTE sulla soglia (escluso). -9302 ha due prodotti validi
		// ma deve comparire UNA volta sola. -9303 ha solo un prodotto ritirato.
		assertThat(repository.findSuppliersWithActiveProductPricedAbove(new BigDecimal("50.00")))
				.extracting(Supplier::getId)
				.filteredOn(SupplierRepositoryTest::isFixture)
				.containsExactly(-9302);

		// 49.99: ora anche -9301 supera la soglia. Ordine per id crescente.
		assertThat(repository.findSuppliersWithActiveProductPricedAbove(new BigDecimal("49.99")))
				.extracting(Supplier::getId)
				.filteredOn(SupplierRepositoryTest::isFixture)
				.containsExactly(-9302, -9301);
	}
}
