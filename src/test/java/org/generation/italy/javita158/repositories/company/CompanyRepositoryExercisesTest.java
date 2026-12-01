package org.generation.italy.javita158.repositories.company;

import jakarta.persistence.EntityManager;
import org.generation.italy.javita158.controllers.tropico.ResourceController;
import org.generation.italy.javita158.repositories.tropico.ResourceRepository;
import org.generation.italy.javita158.services.tropico.TropicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica l'infrastruttura del laboratorio sul company esistente, senza seed o scritture.
 * Non contiene le soluzioni dei TODO: gli studenti aggiungeranno i test delle loro query.
 */
// Avvia l'intero contesto Spring senza aprire un server web (più leggero e veloce per i test)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
// Attiva il profilo "company" (carica la configurazione del database company e ignora gli altri pacchetti come "tropico")
@ActiveProfiles("company")
// Apre una transazione in sola lettura: garantisce che nessun test possa modificare o sporcare il database
@Transactional(readOnly = true)
class CompanyRepositoryExercisesTest {

    // Contiene tutti i bean (Repository, Service, Controller) creati e gestiti da Spring
    @Autowired
    private ApplicationContext context;

    // Oggetto standard di JPA che permette di ispezionare le tabelle e le entity mappate da Hibernate
    @Autowired
    private EntityManager entityManager;

    @Test
    void companyProfileManagesOnlyCompanyEntities() {
        // 1. Chiedo a JPA l'elenco di tutte le classi @Entity caricate in questo profilo
        // 2. Estraggo il nome semplice di ogni classe (es. "Category", "Order")
        // 3. Verifico che siano esattamente le 8 entity del database company (senza ordine obbligatorio)
        assertThat(entityManager.getMetamodel().getEntities())
                .extracting(entity -> entity.getJavaType().getSimpleName())
                .containsExactlyInAnyOrder("Category", "Customer", "Employee", "Order",
                        "OrderDetail", "Product", "Shipper", "Supplier");
    }

    @Test
    void companyProfileRegistersItsEightRepositoriesWithoutTropicoComponents() {
        // 1. Verifico che Spring abbia creato esattamente 8 bean di tipo JpaRepository (le 8 repository di company)
        assertThat(context.getBeansOfType(JpaRepository.class)).hasSize(8);

        // 2. Verifico che i componenti dell'altro esercizio ("tropico") NON siano stati caricati grazie a @ActiveProfiles("company")
        assertThat(context.getBeansOfType(ResourceRepository.class)).isEmpty();
        assertThat(context.getBeansOfType(TropicoService.class)).isEmpty();
        assertThat(context.getBeansOfType(ResourceController.class)).isEmpty();
    }

    @Test
    void everyEmptyRepositoryAlreadySupportsInheritedReadOperations() {
        // 1. Ciclo su tutte e 8 le repository registrate nel contesto Spring
        for (JpaRepository<?, ?> repository : context.getBeansOfType(JpaRepository.class).values()) {
            // 2. Verifico che il metodo standard count() funzioni e restituisca un numero >= 0
            assertThat(repository.count()).isNotNegative();

            // 3. Carico al massimo una riga (pagina 0, dimensione 1) per verificare che il mapping
            //    tra le colonne del database PostgreSQL e i tipi Java delle entity non generi errori
            assertThat(repository.findAll(PageRequest.of(0, 1)).getContent()).hasSizeLessThanOrEqualTo(1);
        }
    }
}
