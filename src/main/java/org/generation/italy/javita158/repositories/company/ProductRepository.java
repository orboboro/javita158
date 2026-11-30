package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Product;
import org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.awt.print.Pageable;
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
    List<Product> findByDiscontinued(Integer status);

    // TODO PR3 [Livello 2 - DERIVATA]
    // Dati BigDecimal minimum e maximum, cercare unitPrice fra gli estremi INCLUSI.
    // Restituire List<Product>, ordinata per unitPrice crescente e poi id crescente.
    List<Product> findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(BigDecimal minimum, BigDecimal maximum);

    // TODO PR4 [Livello 3 - DERIVATA + JPQL, DUE METODI]
    // Dato String categoryName, trovare i prodotti della categoria con quel nome.
    // Restituire List<Product>. Prima attraversare category.categoryName nel nome
    // del metodo, poi riscrivere la ricerca con un JOIN in JPQL. Confrontare gli id.
    List<Product> findByCategoryCategoryNameOrderByIdAsc(String categoryName);

    @Query("""
        SELECT p
        FROM Product p INNER JOIN p.category c
        WHERE c.categoryName = :categoryName
        ORDER BY p.id ASC
        """)
    List<Product> findByCategoryCategoryNameOrderedJpql(@Param("categoryName") String categoryName);

    // TODO PR5 [Livello 3 - JPQL, PARENTESI]
    // Dati BigDecimal threshold e String country, trovare i prodotti per cui:
    // discontinued = 0 E (unitPrice < threshold O supplier.country = country).
    // Restituire List<Product>, ordinata per id. Un prodotto ritirato va sempre escluso,
    // anche se il suo fornitore è del paese richiesto. Riflettere sulla precedenza AND/OR.
    @Query("""
        SELECT p
        FROM Product p
        WHERE p.discontinued = 0 AND (p.unitPrice < :threshold OR p.supplier.country = :country)
        ORDER BY p.id
    """)
    List<Product> findActiveProductsCheapOrFromCountry(@Param("threshold") BigDecimal threshold, @Param("country") String country);

    // TODO PR6 [Livello 4 - JPQL, PAGE]
    // Come PR4, ma Page<Product> con String categoryName e Pageable.
    // Usare @Query senza countQuery: per questo filtro Spring sa ottenere il totale.
    // Dal chiamante ordinare per unitPrice e poi id; verificare una prima pagina piena.
    // Facoltativo: scrivere anche countQuery e confrontare i totali delle due versioni.
    @Query("""
        SELECT p
        FROM Product p JOIN p.category c
        WHERE c.categoryName = :categoryName
    """)
    Page<Product> findByCategoryCategoryNameOrderedPage(@Param("categoryName") String categoryName,
                                                        Pageable pageable);

    //VERSIONE FACOLTATIVA CON COUNT
    @Query(
            value = """
        SELECT p
        FROM Product p JOIN p.category c
        WHERE c.categoryName = :categoryName
        """,
            countQuery = """
        SELECT COUNT(p)
        FROM Product p JOIN p.category c
        WHERE c.categoryName = :categoryName
        """
    )
    Page<Product> findByCategoryCategoryNameWithExplicitCount(
            @Param("categoryName") String categoryName,
            Pageable pageable
    );

    // TODO PR7 [Livello 4 - JPQL, JOIN FETCH]
    // Dato Integer id, restituire Optional<Product> caricando anche category e supplier
    // nella stessa SELECT. Restituire Optional.empty() se l'id non esiste.
    // Usare FETCH sulle due relazioni ManyToOne; osservare il log SQL.
    @Query("""
        SELECT p
        FROM Product p LEFT JOIN FETCH p.category LEFT JOIN FETCH p.supplier
        WHERE p.id = :id
    """)
    Optional<Product> findByIdWithCategoryAndSupplier(@Param("id") Integer id);


    // TODO PR8 [Livello 5 - JPQL, SOTTOQUERY]
    // Restituire List<Product> con unitPrice maggiore della media di TUTTI i prodotti,
    // inclusi quelli ritirati. Ordinare per prezzo decrescente, poi id crescente.
    @Query("""
    SELECT p
    FROM Product p
    WHERE p.unitPrice > (
        SELECT AVG(p2.unitPrice)
        FROM Product p2
        )
    ORDER BY p.unitPrice DESC, p.id ASC
    """)
    List<Product> findByUnitPriceAboveAverage();

    // TODO PR9 [Livello 5 - JPQL, GROUP BY/HAVING + DTO]
    // Dato long minimumProducts >= 1, produrre una riga per categoria con almeno N prodotti.
    // Restituire List<CategoryProductSummary>: categoryId, categoryName, productCount,
    // averagePrice. Includere prodotti ritirati; escludere categorie senza prodotti.
    // Usare SELECT NEW con la classe fornita; ordinare per categoryId crescente.
    @Query("""
    SELECT NEW org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary(c.id, c.categoryName, COUNT(p), AVG(p.unitPrice))
    FROM Product p JOIN p.category c
    GROUP BY c.id, c.categoryName
    HAVING COUNT(p) >= :minimumProducts
    ORDER BY c.id ASC
    """)
    List<CategoryProductSummary> findCategorySummariesWithMinimumProducts(@Param("minimumProducts") long minimumProducts);
}
