package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Employee;
import org.generation.italy.javita158.repositories.company.projections.EmployeeManagerView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Test di EmployeeRepository sul database company già configurato (PostgreSQL).
 *
 * Come in CategoryRepositoryTest:
 * - @DataJpaTest apre una transazione per ogni test e alla fine fa ROLLBACK:
 *   i dipendenti inseriti qui spariscono da soli, non serve pulire a mano.
 * - @Sql inserisce i dati di prova prima di OGNI test.
 * - Usiamo id negativi, così non ci scontriamo con i dipendenti già presenti.
 *
 * I nostri dati di prova (una piccola gerarchia):
 *
 *   -9201 __EM_BOSS   (nessun manager)       assunto 1900-01-10
 *     ├── -9202 __EM_A  (manager -9201)      assunto 1900-01-05
 *     └── -9203 __EM_B  (manager -9201)      assunto 1900-01-05
 *           └── -9204 __EM_C (manager -9203) assunto 1900-02-01
 *
 * Le date sono nel 1900: nel database reale nessuno è stato assunto così presto,
 * quindi una ricerca "assunti prima del 1900-02-01" trova SOLO i nostri dipendenti.
 *
 * Dati aggiunti per EM1 ed EM6 (fuori dalla gerarchia, assunti a marzo: non cambiano i test sopra):
 *   -9205 __EM_A  (nessun manager)  stesso cognome di -9202
 *   -9206 __em_a  (nessun manager)  stesso cognome in minuscolo
 *   ordini gestiti: -9202 -> 3 (uno non spedito: conta lo stesso), -9203 -> 2, tutti gli altri -> 0
 *
 * Esecuzione: mvnw -B -Dtest=EmployeeRepositoryTest test
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
        insert into employees (empid, lastname, firstname, title, titleofcourtesy,
                               birthdate, hiredate, address, city, country, phone, mgrid) values
            (-9201, '__EM_BOSS', 'Test', 'Boss',  'Mr.', '1870-01-01', '1900-01-10', 'Via Test 1', 'Roma', 'Italy', '000', null),
            (-9202, '__EM_A',    'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-05', 'Via Test 2', 'Roma', 'Italy', '000', -9201),
            (-9203, '__EM_B',    'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-05', 'Via Test 3', 'Roma', 'Italy', '000', -9201),
            (-9204, '__EM_C',    'Test', 'Staff', 'Mr.', '1870-01-01', '1900-02-01', 'Via Test 4', 'Roma', 'Italy', '000', -9203),
            (-9205, '__EM_A',    'Omonimo', 'Staff', 'Mr.', '1870-01-01', '1900-03-01', 'Via Test 5', 'Roma', 'Italy', '000', null),
            (-9206, '__em_a',    'Minusc.', 'Staff', 'Mr.', '1870-01-01', '1900-03-01', 'Via Test 6', 'Roma', 'Italy', '000', null);

        insert into shippers (shipperid, companyname, phone) values
            (-9290, '__EM_SHIPPER', '000');

        insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight,
                            shipname, shipaddress, shipcity, shipregion, shippostalcode, shipcountry) values
            (-9201, null, -9202, '1990-01-01', '1990-01-10', '1990-01-05', -9290, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
            (-9202, null, -9202, '1990-01-01', '1990-01-10', '1990-01-05', -9290, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
            (-9203, null, -9202, '1990-01-01', '1990-01-10', null,         -9290, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
            (-9204, null, -9203, '1990-01-01', '1990-01-10', '1990-01-05', -9290, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
            (-9205, null, -9203, '1990-01-01', '1990-01-10', '1990-01-05', -9290, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy');
        """)
class EmployeeRepositoryTest {

	@Autowired
	private EmployeeRepository repository;

	@Test
	void findByManagerIsNull() {
		// ACT
		var result = repository.findByManagerIsNull();

		// ASSERT: il database contiene anche altri dipendenti, quindi controlliamo solo
		// che il nostro capo ci sia e che i suoi subordinati NON ci siano.
		assertThat(result)
				.extracting(Employee::getId)
				.contains(-9201)
				.doesNotContain(-9202, -9203, -9204);
	}

	@Test
	void findByHireDateBeforeOrderByHireDateAscIdAsc() {
		// ARRANGE: -9204 è stato assunto ESATTAMENTE in questa data, quindi va escluso.
		var cutoff = LocalDateTime.of(1900, 2, 1, 0, 0);

		// ACT
		var result = repository.findByHireDateBeforeOrderByHireDateAscIdAsc(cutoff);

		// ASSERT: qui l'ordine conta.
		// -9203 e -9202 hanno la stessa data: vince l'id più piccolo (-9203 < -9202).
		// Poi viene -9201, assunto più tardi (10 gennaio).
		assertThat(result)
				.extracting(Employee::getId)
				.containsExactly(-9203, -9202, -9201);
	}

	@Test
	void findByManagerId() {
		// ACT
		var result = repository.findByManagerId(-9201);

		// ASSERT: solo i subordinati DIRETTI. -9204 è "nipote" del capo, quindi non c'è.
		assertThat(result)
				.extracting(Employee::getId)
				.containsExactlyInAnyOrder(-9202, -9203);
	}

	@Test
	void findByManagerIdJPQL() {
		// La versione JPQL deve dare lo stesso risultato della versione derivata.
		var result = repository.findByManagerIdJPQL(-9201);

		assertThat(result)
				.extracting(Employee::getId)
				.containsExactlyInAnyOrder(-9202, -9203);
	}

	@Test
	void findByManagerIdReturnsAnEmptyListWhenEmployeeHasNoSubordinates() {
		// -9204 non è manager di nessuno: ci aspettiamo una lista vuota, non null.
		assertThat(repository.findByManagerId(-9204)).isEmpty();
		assertThat(repository.findByManagerIdJPQL(-9204)).isEmpty();
	}

	@Test
	void findAllFromManager() {
		// ACT
		var result = repository.findAllFromManager();

		// ASSERT: teniamo solo le righe dei nostri dipendenti di prova (id negativi -92xx)
		// e controlliamo id, cognome e cognome del manager.
		// Il capo non ha manager: managerLastName deve essere null (LEFT JOIN).
		// La query ordina per id crescente, quindi usiamo containsExactly.
		assertThat(result)
				.filteredOn(view -> view.getEmployeeId() >= -9204 && view.getEmployeeId() <= -9201)
				.extracting(EmployeeManagerView::getEmployeeId,
						EmployeeManagerView::getLastName,
						EmployeeManagerView::getManagerLastName)
				.containsExactly(
						tuple(-9204, "__EM_C", "__EM_B"),
						tuple(-9203, "__EM_B", "__EM_BOSS"),
						tuple(-9202, "__EM_A", "__EM_BOSS"),
						tuple(-9201, "__EM_BOSS", null));
	}

	@Test
	void findByLastName() {
		// Due persone con lo stesso cognome: ecco perché List e non Optional.
		// NON -9206 ("__em_a"): il confronto è esatto, maiuscole comprese.
		assertThat(repository.findByLastName("__EM_A"))
				.extracting(Employee::getId)
				.containsExactlyInAnyOrder(-9202, -9205);

		assertThat(repository.findByLastName("__EM_NESSUNO")).isEmpty();
	}

	@Test
	void findEmployeesWithMoreThanASpecificNumberOrders() {
		// I dipendenti reali hanno molti ordini: teniamo solo i nostri (-9206..-9201).
		// 0: chi ha almeno un ordine. Chi ne ha 0 NON supera 0 e resta fuori.
		assertThat(repository.findEmployeesWithMoreThanASpecificNumberOrders(0))
				.extracting(Employee::getId)
				.filteredOn(id -> id >= -9206 && id <= -9201)
				.containsExactly(-9203, -9202);

		// 2: -9203 ha ESATTAMENTE 2 ordini. Il confronto è stretto (>), quindi esce.
		assertThat(repository.findEmployeesWithMoreThanASpecificNumberOrders(2))
				.extracting(Employee::getId)
				.filteredOn(id -> id >= -9206 && id <= -9201)
				.containsExactly(-9202);

		// 3: -9202 ne ha esattamente 3: nessuno dei nostri dipendenti.
		assertThat(repository.findEmployeesWithMoreThanASpecificNumberOrders(3))
				.extracting(Employee::getId)
				.filteredOn(id -> id >= -9206 && id <= -9201)
				.isEmpty();
	}
}
