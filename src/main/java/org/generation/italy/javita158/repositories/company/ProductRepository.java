package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Product;
import org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Prezzi, relazioni, paginazione e report. discontinued è Integer (0/1), non Boolean. */
public interface ProductRepository extends JpaRepository<Product, Integer> {

    // TODO PR1 [Livello 1 - DERIVATA]
    // Dato BigDecimal threshold, trovare i prodotti con unitPrice strettamente minore.
    // Restituire List<Product>. Un prodotto esattamente sulla soglia va escluso.
	List<Product> findByUnitPriceLessThan(BigDecimal threshold);

    // TODO PR2 [Livello 1 - DERIVATA]
    // Dato Integer status, restituire List<Product> con quel valore di discontinued.
    // Provare 0 (in vendita) e 1 (ritirato). Non usare True/False nel nome del metodo.
	List<Product> findByDiscontinued (Integer status);

    // TODO PR3 [Livello 2 - DERIVATA]
    // Dati BigDecimal minimum e maximum, cercare unitPrice fra gli estremi INCLUSI.
    // Restituire List<Product>, ordinata per unitPrice crescente e poi id crescente.
	List<Product> findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(BigDecimal minimum, BigDecimal maximum);

    // TODO PR4 [Livello 3 - DERIVATA + JPQL, DUE METODI]
    // Dato String categoryName, trovare i prodotti della categoria con quel nome.
    // Restituire List<Product>. Prima attraversare category.categoryName nel nome
    // del metodo, poi riscrivere la ricerca con un JOIN in JPQL. Confrontare gli id.
	List<Product> findByCategoryCategoryName(String categoryName);

	@Query("""
		select p from Product p
		join p.category c
		where c.categoryName = :categoryName
	""")
	List<Product> findByCategoryCategoryNameJPQL (@Param("categoryName")String categoryName);

    // TODO PR5 [Livello 3 - JPQL, PARENTESI]
    // Dati BigDecimal threshold e String country, trovare i prodotti per cui:
    // discontinued = 0 E (unitPrice < threshold O supplier.country = country).
    // Restituire List<Product>, ordinata per id. Un prodotto ritirato va sempre escluso,
    // anche se il suo fornitore è del paese richiesto. Riflettere sulla precedenza AND/OR.
	@Query("""
		select p from Product p
		join p.supplier s
		where p.discontinued = 0 and (p.unitPrice < :threshold or s.country = :country)
		order by p.id asc
	""")
	List<Product> findByPriceOrCountry(@Param("threshold") BigDecimal threshold, @Param("country") String country);

    // TODO PR6 [Livello 4 - JPQL, PAGE]
    // Come PR4, ma Page<Product> con String categoryName e Pageable.
    // Usare @Query senza countQuery: per questo filtro Spring sa ottenere il totale.
    // Dal chiamante ordinare per unitPrice e poi id; verificare una prima pagina piena.
    // Facoltativo: scrivere anche countQuery e confrontare i totali delle due versioni.
	@Query(value = """
        select p from Product p
        join p.category c
        where c.categoryName = :categoryName
    """,
	countQuery = """
        select count(p) from Product p
        join p.category c
        where c.categoryName = :categoryName
    """)
	Page<Product> findPageByCategoryName(@Param("categoryName") String categoryName, Pageable pageable);

    // TODO PR7 [Livello 4 - JPQL, JOIN FETCH]
    // Dato Integer id, restituire Optional<Product> caricando anche category e supplier
    // nella stessa SELECT. Restituire Optional.empty() se l'id non esiste.
    // Usare FETCH sulle due relazioni ManyToOne; osservare il log SQL.
	@Query("""
		select p from Product p
		left join fetch p.category
		left join fetch p.supplier
		where p.id = :id
	""")
	Optional<Product> findByIdWithCategoryAndSupplier(@Param("id") Integer id);

    // TODO PR8 [Livello 5 - JPQL, SOTTOQUERY]
    // Restituire List<Product> con unitPrice maggiore della media di TUTTI i prodotti,
    // inclusi quelli ritirati. Ordinare per prezzo decrescente, poi id crescente.
	@Query("""
		select p from Product p
		where p.unitPrice > (select avg(p2.unitPrice) from Product p2)
		order by p.unitPrice desc, p.id asc
	""")
	List<Product> findProductsPricedAboveAverage();

    // TODO PR9 [Livello 5 - JPQL, GROUP BY/HAVING + DTO]
    // Dato long minimumProducts >= 1, produrre una riga per categoria con almeno N prodotti.
    // Restituire List<CategoryProductSummary>: categoryId, categoryName, productCount,
    // averagePrice. Includere prodotti ritirati; escludere categorie senza prodotti.
    // Usare SELECT NEW con la classe fornita; ordinare per categoryId crescente.
	@Query("""
    select new org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary(
        c.id, c.categoryName, count(p), avg(p.unitPrice))
    from Product p
    join p.category c
    group by c.id, c.categoryName
    having count(p) >= :minimumProducts
    order by c.id asc
    """)
	List<CategoryProductSummary> summarizeCategoriesWithMinimumProducts(@Param("minimumProducts") long minimumProducts);
}
