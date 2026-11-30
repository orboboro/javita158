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

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone, mgrid) values
                (-9101, '__EM_BOSS__', 'Boss', 'CEO', 'Mr.', '1970-01-01 00:00:00', '2010-01-01 00:00:00', 'Addr', 'City', 'Country', '111', null),
                (-9102, '__EM_SUB__',  'Sub1', 'Rep', 'Ms.', '1985-01-01 00:00:00', '2015-05-01 00:00:00', 'Addr', 'City', 'Country', '222', -9101),
                (-9103, '__EM_SUB__',  'Sub2', 'Rep', 'Mr.', '1990-01-01 00:00:00', '2020-01-01 00:00:00', 'Addr', 'City', 'Country', '333', -9102);
            """)
    void em1_to_em5_queriesAndHierarchy() {
        // EM1: findByLastName
        assertThat(repository.findByLastName("__EM_SUB__"))
                .extracting(Employee::getId)
                .containsExactlyInAnyOrder(-9102, -9103);

        // EM2: findByManagerIsNull
        assertThat(repository.findByManagerIsNull())
                .extracting(Employee::getId)
                .contains(-9101)
                .doesNotContain(-9102, -9103);

        // EM3: hireDate strettamente prima del cutoff
        var cutoff = LocalDateTime.of(2020, 1, 1, 0, 0);
        assertThat(repository.findByHireDateBeforeOrderByHireDateAscIdAsc(cutoff))
                .extracting(Employee::getId)
                .containsSubsequence(-9101, -9102)
                .doesNotContain(-9103);

        // EM4: subordinati DIRETTI di -9101 (solo -9102, non -9103)
        assertThat(repository.findByManagerId(-9101)).extracting(Employee::getId).containsExactly(-9102);
        assertThat(repository.findByManagerIdJpql(-9101)).extracting(Employee::getId).containsExactly(-9102);

        // EM5: LEFT JOIN DTO con managerLastName
        var views = repository.findAllWithManagerLastName();
        assertThat(views)
                .filteredOn(v -> v.getEmployeeId() < 0)
                .extracting(EmployeeManagerView::getEmployeeId, EmployeeManagerView::getManagerLastName)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(-9103, "__EM_SUB__"),
                        org.assertj.core.groups.Tuple.tuple(-9102, "__EM_BOSS__"),
                        org.assertj.core.groups.Tuple.tuple(-9101, null)
                );

    }

    @Test
    @Sql(statements = """
            insert into employees (empid, lastname, firstname, title, titleofcourtesy, birthdate, hiredate, address, city, country, phone) values
                (-9601, '__EM6_A__', 'A', 'Rep', 'Mr.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Country', '111'),
                (-9602, '__EM6_B__', 'B', 'Rep', 'Ms.', '1980-01-01 00:00:00', '2015-01-01 00:00:00', 'Addr', 'City', 'Country', '222');
            insert into shippers (shipperid, companyname, phone) values
                (-9601, 'Ship', '111');
            insert into orders (orderid, custid, empid, orderdate, requireddate, shipperid, freight, shipname, shipaddress, shipcity, shipcountry) values
                (-9601, null, -9601, '2023-01-01 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Country'),
                (-9602, null, -9601, '2023-01-02 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Country'),
                (-9603, null, -9602, '2023-01-03 00:00:00', '2023-01-10 00:00:00', -9601, 10.0, 'S', 'A', 'C', 'Country');
            """)
    void em6_findEmployeesWithMoreThanOrders() {
        // Strettamente maggiore di 1: solo -9601 (ha 2 ordini), escluso -9602 (ha 1 ordine)
        assertThat(repository.findEmployeesWithMoreThanOrders(1L))
                .extracting(Employee::getId)
                .contains(-9601)
                .doesNotContain(-9602);
    }
}
