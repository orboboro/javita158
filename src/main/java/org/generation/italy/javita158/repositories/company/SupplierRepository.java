package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/** Esercizi sui fornitori. */
public interface SupplierRepository extends JpaRepository<Supplier, Integer> {

    // TODO SU1 [Livello 1 - DERIVATA]
    // Dato String city, restituire List<Supplier> dei fornitori di quella città.
    List<Supplier> findByCity(String name);

    // TODO SU2 [Livello 2 - DERIVATA]
    // Data Collection<String> countries non vuota, cercare i fornitori di uno dei paesi.
    // Restituire List<Supplier>. Non passare una stringa contenente paesi separati da virgole.
    List<Supplier> findByCountryIn(Collection<String> countries);

    // TODO SU3 [Livello 2 - DERIVATA]
    // Dato String country, restituire long: quanti fornitori sono di quel paese?
    // Usare una query di conteggio; non caricare la lista per chiamare size().
    long countByCountry(String country);
    // Tradotto in SQL: select count(e) from Entity e where e.name = ?

    // TODO SU4 [Livello 3 - JPQL]
    // Riscrivere SU2 con IN e un parametro nominato; restituire List<Supplier>.
    // Confrontare gli insiemi di id, senza presumere un ordine implicito.
    @Query("""
        select s from Supplier s where s.country in :countries
    """)
    List<Supplier> findByCountryInJPQL(@Param("countries") Collection<String> countries);

    // TODO SU5 [Livello 5 - JPQL, EXISTS]
    // Dato BigDecimal threshold, trovare i fornitori con almeno un prodotto
    // non ritirato (discontinued = 0) e con unitPrice strettamente maggiore della soglia.
    // Restituire List<Supplier>, ogni fornitore una sola volta, in ordine di id.
    @Query("""
        select distinct s
        from Supplier s
        where exists (select 1 from Product p where p.supplier = s and p.discontinued = 0 and p.unitPrice > :threshold)
        order by s.id
    """)
    List<Supplier> findByUnitPriceAndWithAtLeastOneNotDiscontinuedProduct(@Param("threshold") BigDecimal threshold);
}
