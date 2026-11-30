package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Shipper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
class ShipperRepositoryTest {

    @Autowired
    private ShipperRepository repository;

    @Test
    @Sql(statements = """
            insert into shippers (shipperid, companyname, phone) values
                (-9101, '__SH1_EXACT__', '111-111'),
                (-9102, '__sh1_exact__', '222-222');
            """)
    void sh1_findByCompanyNameReturnsExactMatch() {
        var result = repository.findByCompanyName("__SH1_EXACT__");

        assertThat(result)
                .extracting(Shipper::getId)
                .containsExactly(-9101);
    }

    @Test
    @Sql(statements = """
            insert into shippers (shipperid, companyname, phone) values
                (-9202, '__SH2_Alpha', '111-111'),
                (-9201, '__sh2_alpha', '222-222'),
                (-9203, '__SH2_Beta', '333-333'),
                (-9204, 'Other__SH2_Alpha', '444-444');
            """)
    void sh2_findByCompanyNameStartingWithIgnoreCaseOrdersByNameThenId() {
        var result = repository.findByCompanyNameStartingWithIgnoreCaseOrderByCompanyNameAscIdAsc("__SH2_ALPHA");

        assertThat(result)
                .extracting(Shipper::getId)
                .containsExactly(-9202, -9201);
    }

    @Test
    @Sql(statements = """
            insert into shippers (shipperid, companyname, phone) values
                (-9302, '__SH3_Unused2', '111-111'),
                (-9301, '__SH3_Unused1', '222-222');
            """)
    void sh3_findUnusedShippersReturnsShippersWithoutOrdersOrderedById() {
        var result = repository.findUnusedShippers();

        assertThat(result)
                .extracting(Shipper::getId)
                .containsSubsequence(-9302, -9301);
    }
}
