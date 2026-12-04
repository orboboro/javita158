package org.generation.italy.javita158.repositories.company;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dati di prova (id -96xx):
 *
 *   categorie:  -9601 __PR_BEV   -9602 __PR_FOOD   -9603 __PR_EMPTY (senza prodotti)   -9604 __pr_bev
 *   fornitori:  -9601 paese __PR_ITA   -9602 paese __PR_FRA
 *
 *   prodotto  categoria  fornitore      prezzo   discontinued
 *   -9601     -9601      -9601 (ITA)      10.00  0
 *   -9602     -9601      -9602 (FRA)      20.00  0
 *   -9603     -9601      -9602 (FRA)      50.00  1
 *   -9604     -9602      -9601 (ITA)      19.99  1
 *   -9605     -9602      -9602 (FRA)      20.00  0
 *   -9606     -9602      -9601 (ITA)    5000.00  0
 *   -9607     -9604      -9602 (FRA)       0.00  0
 *
 * Nel database ci sono 78 prodotti reali (prezzi 2.50 - 263.50, media 30.59):
 * dove la query non filtra su valori __PR_*, tenere solo gli id -9607..-9601.
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into categories (categoryid, categoryname, description) values
			(-9601, '__PR_BEV',   'Categoria di prova'),
			(-9602, '__PR_FOOD',  'Categoria di prova'),
			(-9603, '__PR_EMPTY', 'Categoria senza prodotti'),
			(-9604, '__pr_bev',   'Nome in minuscolo');

		insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, region, postalcode, country, phone, fax) values
			(-9601, '__PR_SUP_ITA', 'Test', 'Owner', 'Via Test 1', 'Roma',  null, null, '__PR_ITA', '000', null),
			(-9602, '__PR_SUP_FRA', 'Test', 'Owner', 'Via Test 2', 'Paris', null, null, '__PR_FRA', '000', null);

		insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
			(-9601, '__PR_P1', -9601, -9601,   10.00, 0),
			(-9602, '__PR_P2', -9602, -9601,   20.00, 0),
			(-9603, '__PR_P3', -9602, -9601,   50.00, 1),
			(-9604, '__PR_P4', -9601, -9602,   19.99, 1),
			(-9605, '__PR_P5', -9602, -9602,   20.00, 0),
			(-9606, '__PR_P6', -9601, -9602, 5000.00, 0),
			(-9607, '__PR_P7', -9602, -9604,    0.00, 0);
		""")
class ProductRepositoryTest {

	@Autowired
	private ProductRepository repository;

	@Test
	void findByUnitPriceLessThan() {
		// 20.00 -> filtrare -9607..-9601: -9601, -9604, -9607 (prezzo 0 incluso)
		//          NON -9602 e -9605: sono ESATTAMENTE sulla soglia
	}

	@Test
	void findByDiscontinued() {
		// 1 -> filtrare: -9603, -9604
		// 0 -> filtrare: -9601, -9602, -9605, -9606, -9607
	}

	@Test
	void findByUnitPriceBetweenOrderByUnitPriceAscIdAsc() {
		// (10.00, 20.00) -> filtrare: [-9601, -9604, -9605, -9602]
		//   estremi inclusi; -9605 e -9602 costano entrambi 20.00: vince l'id più piccolo
		// (20.00, 20.00) -> filtrare: [-9605, -9602]   intervallo di un solo valore
	}

	@Test
	void findByCategoryCategoryName() {
		// "__PR_BEV"   -> -9601, -9602, -9603 (NON -9607, categoria "__pr_bev")
		// "__PR_EMPTY" -> lista vuota (la categoria esiste ma non ha prodotti)
	}

	@Test
	void findByCategoryCategoryNameJPQL() {
		// Stessi casi della versione derivata: confrontare gli INSIEMI di id.
	}

	@Test
	void findByPriceOrCountry() {
		// (20.00, "__PR_ITA") -> filtrare: [-9607, -9606, -9601]
		//   -9601: economico E italiano     -9606: caro ma italiano     -9607: prezzo 0, francese
		//   NON -9604: economico e italiano, ma RITIRATO (controllo delle parentesi AND/OR)
		//   NON -9602, -9605: prezzo uguale alla soglia, francesi
		//   NON -9603: ritirato
	}

	@Test
	void findPageByCategoryName() {
		// "__PR_BEV",  PageRequest.of(p, 2, Sort.by("unitPrice", "id"))
		//   pagina 0 -> [-9601, -9602] (piena), totalElements 3, totalPages 2
		//   pagina 1 -> [-9603]
		// "__PR_FOOD", PageRequest.of(0, 3, Sort.by("unitPrice", "id")) -> [-9604, -9605, -9606], totalPages 1
		// "__PR_EMPTY" -> pagina vuota, totalElements 0
	}

	@Test
	void findByIdWithCategoryAndSupplier() {
		// -9601 -> presente; category.categoryName "__PR_BEV", supplier.country "__PR_ITA"
		//          (leggibili anche fuori transazione grazie al FETCH)
		// -9699 -> Optional.empty()
	}

	@Test
	void findProductsPricedAboveAverage() {
		// La media include ANCHE i prodotti di prova (e quelli ritirati): (78 reali + 7) ≈ 88.30.
		// Filtrare -9607..-9601: [-9606]
		// NON -9603 (50.00): supererebbe la media dei soli prodotti reali (30.59),
		// ma non quella calcolata dalla sottoquery, che vede anche il prodotto da 5000.
	}

	@Test
	void summarizeCategoriesWithMinimumProducts() {
		// Filtrare categoryId -9604..-9601 (ordine per categoryId crescente).
		// 1 -> (-9604, "__pr_bev", 1, 0.0), (-9602, "__PR_FOOD", 3, ≈1679.9967), (-9601, "__PR_BEV", 3, ≈26.6667)
		//      -9603 non compare mai: nessun prodotto. I prodotti ritirati sono contati.
		// 3 -> (-9602, ...), (-9601, ...)   confine incluso
		// 4 -> nessuna riga di prova
		// averagePrice è Double: confrontare con isCloseTo / assertEquals(atteso, valore, delta).
	}
}
