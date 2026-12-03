package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.OrderDetail;
import org.generation.italy.javita158.model.company.OrderDetailId;
import org.generation.italy.javita158.repositories.company.projections.ProductSalesSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/** Una riga d'ordine ha chiave composta (orderId, productId), non un Integer. */
public interface OrderDetailRepository extends JpaRepository<OrderDetail, OrderDetailId> {

    // TODO OD1 [Livello 2 - DERIVATA]
    // Dato Integer minimum, trovare i dettagli con quantity >= minimum.
    // Restituire List<OrderDetail>. L'attributo Java è quantity, la colonna SQL è qty.
    List<OrderDetail> findByQuantityGreaterThanEqual(Integer minimum);

    // TODO OD2 [Livello 3 - DERIVATA]
    // Dato Integer orderId, restituire tutti i dettagli di quell'ordine: List<OrderDetail>.
    // Attraversare order.id. Non confondere l'id dell'ordine con l'intera chiave del dettaglio.
    List<OrderDetail> findByOrder_Id(Integer orderId);

    // TODO OD3 [Livello 3 - JPQL, PIÙ JOIN]
    // Dato String categoryName, trovare i dettagli che contengono prodotti della
    // categoria richiesta. Restituire List<OrderDetail>, ordinata per order.id e product.id.
    // Seguire product.category; non esiste un attributo category su OrderDetail.
    @Query(
        """
       select od
       from OrderDetail od join od.product p join p.category c
       where c.categoryName = :category
       order by od.order.id, p.id
       """)
    List<OrderDetail> findOrderDetailByProductCategoryJPQL(@Param("category") String categoryName);

    // TODO OD4 [Livello 5 - JPQL, AGGREGAZIONE SCALARE]
    // Dato Integer orderId, calcolare il totale dell'ordine come BigDecimal:
    // somma di unitPrice * quantity * (1 - discount) dei suoi dettagli.
    // Usare il prezzo STORICO OrderDetail.unitPrice, non il prezzo corrente del Product.
    // Usare COALESCE per restituire zero se non esistono dettagli per quell'id.
@Query("""
    select COALESCE(SUM(od.unitPrice * od.quantity * (1 - od.discount)), 0)
        from OrderDetail od
        where od.order.id = :orderId
    """)
BigDecimal findTotalOrderByOrderId(@Param("orderId") Integer orderId);

    // TODO OD5 [Livello 5 - JPQL, GROUP BY/HAVING + DTO]
    // Dato long minimumQuantity >= 1, riportare i prodotti la cui quantità totale
    // ordinata è almeno N. Restituire List<ProductSalesSummary>: productId,
    // productName, totalQuantity (Long: SUM di un Integer). Escludere prodotti mai ordinati.
    // Usare SELECT NEW; ordinare per quantità totale decrescente, poi productId.
    // SUM(quantity) conta pezzi; COUNT conta righe: non sono la stessa cosa.ù

    @Query("""
    select new org.generation.italy.javita158.repositories.company.projections.ProductSalesSummary(p.id, p.productName, SUM(od.quantity))
    from OrderDetail od join od.product p
    group by p.id, p.productName
    having SUM(od.quantity) > :minimumQuantity
    order by SUM(od.quantity) desc, p.id
    """)
    List<ProductSalesSummary> findByMinimumQuantutyOfOrderedProduct(@Param("minimumQuantity") long minimumQuantity);
}
