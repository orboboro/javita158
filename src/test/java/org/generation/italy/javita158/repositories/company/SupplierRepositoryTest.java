package org.generation.italy.javita158.repositories.company;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.junit.jupiter.api.Assertions.*;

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

	@Test
	void findByCity() {
		// "__SU_ROMA"    -> -9301, -9302 (NON -9303 in minuscolo, NON -9304 "__SU_ROMA2")
		// "__SU_NESSUNA" -> lista vuota
	}

	@Test
	void findByCountryIn() {
		// List.of("__SU_ITA", "__SU_FRA")              -> -9301, -9302, -9303 (NON -9305 "__SU_ita")
		// List.of("__SU_ITA", "__SU_NESSUNO")          -> -9301, -9302 (un paese assente non dà errore)
		// List.of("__SU_ITA,__SU_FRA") (una stringa)   -> lista vuota
	}

	@Test
	void countByCountry() {
		// "__SU_ITA" -> 2   "__SU_ita" -> 1   "__SU_NESSUNO" -> 0
	}

	@Test
	void findByCountryInJPQL() {
		// Stessi casi di findByCountryIn: confrontare gli INSIEMI di id con la versione derivata.
	}

	@Test
	void findSuppliersWithActiveProductPricedAbove() {
		// Filtrare gli id -9305..-9301 (anche i fornitori reali hanno prodotti cari).
		// 50.00 -> [-9302]          (-9301 è sulla soglia: escluso; -9302 una sola volta pur con 2 prodotti)
		// 49.99 -> [-9302, -9301]   (ordine per id crescente)
		// -9303 mai presente (unico prodotto ritirato), -9305 mai presente (nessun prodotto)
	}
}
