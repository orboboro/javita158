package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Shipper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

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
    void testSh1_findByCompanyName() {
        // 1. Cerco il corriere con nome esattamente uguale a "__SH1_EXACT__" (case-sensitive)
        List<Shipper> result = repository.findByCompanyName("__SH1_EXACT__");

        // 2. Deve restituire solo -9101 ed escludere -9102 (che è in minuscolo)
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(-9101);
    }

    @Test
    @Sql(statements = """
            insert into shippers (shipperid, companyname, phone) values
                (-9202, '__SH2_Alpha', '111-111'),
                (-9201, '__sh2_alpha', '222-222'),
                (-9203, '__SH2_Beta', '333-333'),
                (-9204, 'Other__SH2_Alpha', '444-444');
            """)
    void testSh2_findByCompanyNameStartingWithIgnoreCase() {
        // 1. Cerco i corrieri il cui nome INIZIA con "__SH2_ALPHA" (ignorando maiuscole/minuscole)
        List<Shipper> result = repository.findByCompanyNameStartingWithIgnoreCaseOrderByCompanyNameAscIdAsc("__SH2_ALPHA");

        // 2. Deve trovare solo i primi 2 (-9202 e -9201), escludendo -9203 (Beta) e -9204 (che lo contiene a metà, non all'inizio)
        //    Ordinati prima per nome e poi per ID crescente (-9202 prima di -9201)
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(-9202);
        assertThat(result.get(1).getId()).isEqualTo(-9201);
    }

    @Test
    @Sql(statements = """
            insert into shippers (shipperid, companyname, phone) values
                (-9302, '__SH3_Unused2', '111-111'),
                (-9301, '__SH3_Unused1', '222-222');
            """)
    void testSh3_findUnusedShippers() {
        // 1. Cerco i corrieri che non sono mai stati usati in nessun ordine (NOT EXISTS)
        List<Shipper> result = repository.findUnusedShippers();

        // 2. Verifico che i due corrieri appena inseriti (e mai usati) compaiano nell'ordine corretto per ID (-9302 prima di -9301)
        assertThat(result)
                .extracting(Shipper::getId)
                .containsSubsequence(-9302, -9301);
    }
}
