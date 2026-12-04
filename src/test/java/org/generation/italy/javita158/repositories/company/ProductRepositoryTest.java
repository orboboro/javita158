package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Product;
import org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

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

	/** true se l'id appartiene ai prodotti inseriti da @Sql (-9607..-9601). */
	private static boolean isFixture(Integer id) {
		return id >= -9607 && id <= -9601;
	}

	private static List<Integer> ids(List<Product> products) {
		return products.stream().map(Product::getId).toList();
	}

	@Test
	void findByUnitPriceLessThan() {
		// Soglia STRETTA: -9602 e -9605 costano esattamente 20.00 e restano fuori. Il prezzo 0 entra.
		assertThat(repository.findByUnitPriceLessThan(new BigDecimal("20.00")))
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactlyInAnyOrder(-9601, -9604, -9607);
	}

	@Test
	void findByDiscontinued() {
		assertThat(repository.findByDiscontinued(1))
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactlyInAnyOrder(-9603, -9604);

		assertThat(repository.findByDiscontinued(0))
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactlyInAnyOrder(-9601, -9602, -9605, -9606, -9607);
	}

	@Test
	void findByUnitPriceBetweenOrderByUnitPriceAscIdAsc() {
		// Estremi INCLUSI. -9605 e -9602 costano entrambi 20.00: vince l'id più piccolo.
		assertThat(repository.findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(
						new BigDecimal("10.00"), new BigDecimal("20.00")))
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactly(-9601, -9604, -9605, -9602);

		// Intervallo di un solo valore: minimo = massimo.
		assertThat(repository.findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(
						new BigDecimal("20.00"), new BigDecimal("20.00")))
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactly(-9605, -9602);
	}

	@Test
	void findByCategoryCategoryName() {
		// NON -9607: la sua categoria si chiama "__pr_bev" (minuscolo).
		assertThat(repository.findByCategoryCategoryName("__PR_BEV"))
				.extracting(Product::getId)
				.containsExactlyInAnyOrder(-9601, -9602, -9603);

		// La categoria esiste, ma non ha prodotti.
		assertThat(repository.findByCategoryCategoryName("__PR_EMPTY")).isEmpty();
	}

	@Test
	void findByCategoryCategoryNameJPQL() {
		var derived = repository.findByCategoryCategoryName("__PR_BEV");
		var jpql = repository.findByCategoryCategoryNameJPQL("__PR_BEV");

		assertThat(ids(jpql))
				.containsExactlyInAnyOrder(-9601, -9602, -9603)
				.containsExactlyInAnyOrderElementsOf(ids(derived));

		assertThat(repository.findByCategoryCategoryNameJPQL("__PR_EMPTY")).isEmpty();
	}

	@Test
	void findByPriceOrCountry() {
		var result = repository.findByPriceOrCountry(new BigDecimal("20.00"), "__PR_ITA");

		// -9601: economico e italiano; -9606: caro ma italiano; -9607: prezzo 0, francese.
		// NON -9604: economico E italiano, ma RITIRATO -> verifica le parentesi AND/OR.
		// NON -9602, -9605: prezzo uguale alla soglia e francesi. NON -9603: ritirato.
		assertThat(result)
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactly(-9607, -9606, -9601);
	}

	@Test
	void findPageByCategoryName() {
		var sort = Sort.by("unitPrice", "id");

		var page0 = repository.findPageByCategoryName("__PR_BEV", PageRequest.of(0, 2, sort));
		var page1 = repository.findPageByCategoryName("__PR_BEV", PageRequest.of(1, 2, sort));

		// Prima pagina PIENA: 2 elementi qui, 3 in tutta la ricerca (viene dalla countQuery).
		assertThat(page0.getContent()).extracting(Product::getId).containsExactly(-9601, -9602);
		assertThat(page0.getNumberOfElements()).isEqualTo(2);
		assertThat(page0.getTotalElements()).isEqualTo(3);
		assertThat(page0.getTotalPages()).isEqualTo(2);

		assertThat(page1.getContent()).extracting(Product::getId).containsExactly(-9603);
		assertThat(page1.isLast()).isTrue();

		// Tutto in una pagina: il ritirato da 19.99 viene per primo.
		var food = repository.findPageByCategoryName("__PR_FOOD", PageRequest.of(0, 3, sort));
		assertThat(food.getContent()).extracting(Product::getId).containsExactly(-9604, -9605, -9606);
		assertThat(food.getTotalPages()).isEqualTo(1);

		// Categoria senza prodotti: pagina vuota, totale 0.
		var empty = repository.findPageByCategoryName("__PR_EMPTY", PageRequest.of(0, 2, sort));
		assertThat(empty.getContent()).isEmpty();
		assertThat(empty.getTotalElements()).isZero();
	}

	@Test
	void findByIdWithCategoryAndSupplier() {
		var result = repository.findByIdWithCategoryAndSupplier(-9601);

		assertThat(result).isPresent();
		var product = result.get();

		// category e supplier sono LAZY: senza FETCH sarebbero proxy non ancora caricati.
		// isInitialized dimostra che sono arrivati nella STESSA select del prodotto.
		assertThat(Hibernate.isInitialized(product.getCategory())).isTrue();
		assertThat(Hibernate.isInitialized(product.getSupplier())).isTrue();
		assertThat(product.getCategory().getCategoryName()).isEqualTo("__PR_BEV");
		assertThat(product.getSupplier().getCountry()).isEqualTo("__PR_ITA");
	}

	@Test
	void findByIdWithCategoryAndSupplierReturnsEmptyWhenIdDoesNotExist() {
		assertThat(repository.findByIdWithCategoryAndSupplier(-9699)).isEmpty();
	}

	@Test
	void findProductsPricedAboveAverage() {
		// La media include i 7 prodotti di prova (anche i ritirati): (78 reali + 7) ≈ 88.30.
		// NON -9603 (50.00): supera la media dei soli prodotti reali (30.59), non quella vera.
		assertThat(repository.findProductsPricedAboveAverage())
				.extracting(Product::getId)
				.filteredOn(ProductRepositoryTest::isFixture)
				.containsExactly(-9606);
	}

	@Test
	void summarizeCategoriesWithMinimumProducts() {
		var result = repository.summarizeCategoriesWithMinimumProducts(1).stream()
				.filter(row -> row.getCategoryId() >= -9604 && row.getCategoryId() <= -9601)
				.toList();

		// Ordine per categoryId crescente. -9603 non compare: nessun prodotto.
		assertThat(result)
				.extracting(CategoryProductSummary::getCategoryId)
				.containsExactly(-9604, -9602, -9601);

		// Riga per riga: i prodotti ritirati sono contati. AVG è un Double: confronto con tolleranza.
		var bevLower = result.get(0);
		assertThat(bevLower.getCategoryName()).isEqualTo("__pr_bev");
		assertThat(bevLower.getProductCount()).isEqualTo(1L);
		assertThat(bevLower.getAveragePrice()).isCloseTo(0.0, within(0.0001));

		var food = result.get(1);
		assertThat(food.getProductCount()).isEqualTo(3L);
		assertThat(food.getAveragePrice()).isCloseTo((19.99 + 20.00 + 5000.00) / 3, within(0.0001));

		var bev = result.get(2);
		assertThat(bev.getProductCount()).isEqualTo(3L);
		assertThat(bev.getAveragePrice()).isCloseTo((10.00 + 20.00 + 50.00) / 3, within(0.0001));
	}

	@Test
	void summarizeCategoriesWithMinimumProductsRespectsTheBoundary() {
		// 3: confine incluso; -9604 (1 prodotto) esce.
		assertThat(repository.summarizeCategoriesWithMinimumProducts(3))
				.extracting(CategoryProductSummary::getCategoryId)
				.filteredOn(id -> id >= -9604 && id <= -9601)
				.containsExactly(-9602, -9601);

		assertThat(repository.summarizeCategoriesWithMinimumProducts(4))
				.extracting(CategoryProductSummary::getCategoryId)
				.filteredOn(id -> id >= -9604 && id <= -9601)
				.isEmpty();
	}
}
