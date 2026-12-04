package org.generation.italy.javita158.repositories.company;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dati di prova (id -95xx):
 *
 *   corriere  companyName          usato da
 *   -9501     __SH_Express         ordine -9501
 *   -9502     __SH_Express         nessuno      (nome duplicato)
 *   -9503     __sh_express fast    ordine -9502 (prefisso in minuscolo)
 *   -9504     Fast __SH_Express    nessuno      (contiene il testo, ma non all'inizio)
 *   -9505     __SH_Expres          nessuno      (più corto del prefisso)
 *   -9506     abSH_Express         nessuno      ("_" in LIKE è un jolly: non deve corrispondere a "__")
 */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
		insert into shippers (shipperid, companyname, phone) values
			(-9501, '__SH_Express',      '000'),
			(-9502, '__SH_Express',      '000'),
			(-9503, '__sh_express fast', '000'),
			(-9504, 'Fast __SH_Express', '000'),
			(-9505, '__SH_Expres',       '000'),
			(-9506, 'abSH_Express',      '000');

		insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
			(-9590, '__SH_EMP', 'Test', 'Staff', 'Mr.', '1870-01-01', '1900-01-01', 'Via Test', 'Roma', 'Italy', '000', null);

		insert into orders (orderid, custid, empid, orderdate, requireddate, shippeddate, shipperid, freight,
		                    shipname, shipaddress, shipcity, shipregion, shippostalcode, shipcountry) values
			(-9501, null, -9590, '1990-01-01', '1990-01-10', '1990-01-05', -9501, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy'),
			(-9502, null, -9590, '1990-01-01', '1990-01-10', null,         -9503, 10, 'Test', 'Via Test', 'Roma', null, null, 'Italy');
		""")
class ShipperRepositoryTest {

	@Autowired
	private ShipperRepository repository;

	@Test
	void findByCompanyName() {
		// "__SH_Express" -> -9501, -9502 (NON -9503 minuscolo/più lungo, NON -9505 più corto)
		// "__SH_NESSUNO" -> lista vuota
	}

	@Test
	void findByCompanyNameStartingWithIgnoreCaseOrderByCompanyNameAscIdAsc() {
		// "__sh_EXPRESS" -> [-9502, -9501, -9503]
		//   stesso nome: vince l'id più piccolo; "__sh_express fast" è più lungo, quindi viene dopo.
		//   NON -9504 (testo non all'inizio), NON -9505 (troppo corto), NON -9506 ("ab" al posto di "__").
	}

	@Test
	void findUnusedShippers() {
		// Filtrare -9506..-9501: [-9506, -9505, -9504, -9502]
		// -9501 e -9503 compaiono in un ordine (anche non spedito) e vanno esclusi.
	}
}
