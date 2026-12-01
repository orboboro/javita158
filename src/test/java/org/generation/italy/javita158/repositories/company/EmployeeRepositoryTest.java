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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9101, '__EM1_ROSSI__', 'Mario', 'Rep', 'Mr.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '111', null),
                (-9102, '__EM1_ROSSI__', 'Luigi', 'Rep', 'Mr.', '1985-01-01 00:00:00', '2016-01-01 00:00:00', 'Addr', 'City', 'Italy', '222', null),
                (-9103, '__EM1_VERDI__', 'Anna',  'Rep', 'Ms.', '1990-01-01 00:00:00', '2017-01-01 00:00:00', 'Addr', 'City', 'Italy', '333', null);
            """)
    void testEm1_findByLastName() {
        // 1. Cerco tutti i dipendenti con cognome "__EM1_ROSSI__"
        List<Employee> result = repository.findByLastName("__EM1_ROSSI__");

        // 2. Verifico che siano esattamente 2 (-9101 e -9102), escluso -9103
        assertThat(result).hasSize(2);
        assertThat(result)
                .extracting(Employee::getId)
                .containsExactlyInAnyOrder(-9101, -9102);
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9201, '__EM2_CAPO__', 'Boss', 'CEO', 'Mr.', '1970-01-01 00:00:00', '2010-01-01 00:00:00', 'Addr', 'City', 'Italy', '111', null),
                (-9202, '__EM2_DIP__',  'Sub',  'Rep', 'Ms.', '1985-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '222', -9201);
            """)
    void testEm2_findByManagerIsNull() {
        // 1. Cerco i dipendenti che non hanno un manager (mgrid = null)
        List<Employee> result = repository.findByManagerIsNull();

        // 2. Verifico che il capo (-9201) sia incluso e il subordinato (-9202) sia escluso
        assertThat(result)
                .extracting(Employee::getId)
                .contains(-9201)
                .doesNotContain(-9202);
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9301, '__EM3_A__', 'A', 'Rep', 'Mr.', '1980-01-01 00:00:00', '2010-01-01 00:00:00', 'Addr', 'City', 'Italy', '111', null),
                (-9302, '__EM3_B__', 'B', 'Rep', 'Ms.', '1985-01-01 00:00:00', '2015-05-01 00:00:00', 'Addr', 'City', 'Italy', '222', null),
                (-9303, '__EM3_C__', 'C', 'Rep', 'Mr.', '1990-01-01 00:00:00', '2020-01-01 00:00:00', 'Addr', 'City', 'Italy', '333', null);
            """)
    void testEm3_findByHireDateBefore() {
        // 1. Imposto la data limite al 1° gennaio 2020
        LocalDateTime cutoff = LocalDateTime.of(2020, 1, 1, 0, 0);

        // 2. Cerco gli assunti STRETTAMENTE prima di quella data (ordinati per hireDate e id)
        List<Employee> result = repository.findByHireDateBeforeOrderByHireDateAscIdAsc(cutoff);

        // 3. Verifico che -9301 e -9302 siano inclusi nell'ordine giusto, mentre -9303 (assunto esattamente al cutoff) sia escluso
        assertThat(result)
                .extracting(Employee::getId)
                .containsSubsequence(-9301, -9302)
                .doesNotContain(-9303);
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9401, '__EM4_BOSS__', 'Boss', 'CEO', 'Mr.', '1970-01-01 00:00:00', '2010-01-01 00:00:00', 'Addr', 'City', 'Italy', '111', null),
                (-9402, '__EM4_SUB1__', 'Sub1', 'Rep', 'Ms.', '1985-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '222', -9401),
                (-9403, '__EM4_SUB2__', 'Sub2', 'Rep', 'Mr.', '1990-01-01 00:00:00', '2018-01-01 00:00:00', 'Addr', 'City', 'Italy', '333', -9402);
            """)
    void testEm4_findDirectSubordinates() {
        // 1. Cerco i subordinati DIRETTI del capo -9401 sia con la derivata sia con la JPQL
        List<Employee> derivata = repository.findByManagerId(-9401);
        List<Employee> jpql = repository.findByManagerIdJpql(-9401);

        // 2. Deve restituire SOLO -9402 (subordinato diretto), NON -9403 (che risponde a -9402)
        assertThat(derivata).hasSize(1);
        assertThat(derivata.get(0).getId()).isEqualTo(-9402);

        assertThat(jpql).hasSize(1);
        assertThat(jpql.get(0).getId()).isEqualTo(-9402);
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9501, '__EM5_BOSS__', 'Boss', 'CEO', 'Mr.', '1970-01-01 00:00:00', '2010-01-01 00:00:00', 'Addr', 'City', 'Italy', '111', null),
                (-9502, '__EM5_SUB__',  'Sub1', 'Rep', 'Ms.', '1985-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '222', -9501);
            """)
    void testEm5_findAllWithManagerLastName() {
        // 1. Recupero la vista DTO di tutti i dipendenti (con LEFT JOIN sul manager)
        List<EmployeeManagerView> tutteLeViste = repository.findAllWithManagerLastName();

        // 2. Filtro con un semplice ciclo for solo i due dipendenti inseriti da questo test
        List<EmployeeManagerView> mieViste = new ArrayList<>();
        for (EmployeeManagerView vista : tutteLeViste) {
            if (vista.getEmployeeId() < 0) {
                mieViste.add(vista);
            }
        }

        // 3. Verifico l'ordinamento per employeeId crescente (-9502 prima di -9501)
        //    e controllo che -9501 abbia managerLastName = null mentre -9502 abbia "__EM5_BOSS__"
        assertThat(mieViste).hasSize(2);

        assertThat(mieViste.get(0).getEmployeeId()).isEqualTo(-9502);
        assertThat(mieViste.get(0).getManagerLastName()).isEqualTo("__EM5_BOSS__");

        assertThat(mieViste.get(1).getEmployeeId()).isEqualTo(-9501);
        assertThat(mieViste.get(1).getManagerLastName()).isNull();
    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
                (-9601, '__EM6_A__', 'A', 'Rep', 'Mr.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '111'),
                (-9602, '__EM6_B__', 'B', 'Rep', 'Ms.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Italy', '222');
            insert into shippers (shipperid, companyname, phone) values
                (-9601, 'Ship', '111');
            insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
                (-9601, null, -9601, '2023-01-01 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Italy'),
                (-9602, null, -9601, '2023-01-02 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Italy'),
                (-9603, null, -9602, '2023-01-03 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Italy');
            """)
    void testEm6_findEmployeesWithMoreThanOrders() {
        // 1. Cerco i dipendenti che hanno gestito STRETTAMENTE più di 1 ordine
        List<Employee> result = repository.findEmployeesWithMoreThanOrders(1L);

        // 2. Verifico che -9601 (2 ordini) sia incluso e -9602 (1 ordine, non > 1) sia escluso
        assertThat(result)
                .extracting(Employee::getId)
                .contains(-9601)
                .doesNotContain(-9602);
    }
}
