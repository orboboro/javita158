package org.generation.italy.javita158.repositories.company;

import org.generation.italy.javita158.model.company.Product;
import org.generation.italy.javita158.repositories.company.projections.CategoryProductSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("company")
@Sql(statements = """
        insert into categories (categoryid, categoryname, description) values
            (-9101, '__PR_CAT1__', 'Desc 1'),
            (-9102, '__PR_CAT2__', 'Desc 2');
        insert into suppliers (supplierid, companyname, contactname, contacttitle, address, city, country, phone) values
            (-9101, '__PR_SUP_JP__', 'Taro', 'Sales', 'Addr', 'Tokyo', '__PR_JAPAN__', '111'),
            (-9102, '__PR_SUP_IT__', 'Mario', 'Sales', 'Addr', 'Rome', '__PR_ITALY__', '222');
        insert into products (productid, productname, supplierid, categoryid, unitprice, discontinued) values
            (-9101, 'P1', -9101, -9101, 10.00, 0),
            (-9102, 'P2', -9102, -9101, 20.00, 0),
            (-9103, 'P3', -9101, -9101, 30.00, 1),
            (-9104, 'P4', -9102, -9102, 50.00, 0);
        """)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository repository;

    @Test
    void pr1_to_pr5_filtersAndParentheses() {
        // PR1: unitPrice < 20.00
        assertThat(repository.findByUnitPriceLessThan(new BigDecimal("20.00")))
                .extracting(Product::getId)
                .contains(-9101)
                .doesNotContain(-9102, -9103, -9104);

        // PR2: discontinued = 1
        assertThat(repository.findByDiscontinued(1))
                .extracting(Product::getId)
                .contains(-9103)
                .doesNotContain(-9101, -9102, -9104);

        // PR3: Between estremi inclusi
        assertThat(repository.findByUnitPriceBetweenOrderByUnitPriceAscIdAsc(new BigDecimal("10.00"), new BigDecimal("20.00")))
                .extracting(Product::getId)
                .containsSubsequence(-9101, -9102);

        // PR4: CategoryName derivata e JPQL
        assertThat(repository.findByCategoryCategoryName("__PR_CAT1__"))
                .extracting(Product::getId)
                .containsExactlyInAnyOrder(-9101, -9102, -9103);
        assertThat(repository.findByCategoryNameJpql("__PR_CAT1__"))
                .extracting(Product::getId)
                .containsExactlyInAnyOrder(-9101, -9102, -9103);

        // PR5: Parentesi AND/OR
        assertThat(repository.findActiveByPriceBelowOrSupplierCountry(new BigDecimal("15.00"), "__PR_JAPAN__"))
                .extracting(Product::getId)
                .containsExactly(-9101);
    }

    @Test
    void pr6_pr7_pr8_pr9_paginationFetchSubqueryAndDto() {
        // PR6: Paginazione
        var pageable = PageRequest.of(0, 2, Sort.by("unitPrice", "id"));
        var page = repository.findPageByCategoryName("__PR_CAT1__", pageable);
        assertThat(page.getContent()).extracting(Product::getId).containsExactly(-9101, -9102);
        assertThat(page.getTotalElements()).isEqualTo(3);

        // PR7: JOIN FETCH e Optional.empty()
        var found = repository.findByIdWithCategoryAndSupplier(-9101);
        assertThat(found).isPresent();
        assertThat(found.get().getCategory().getCategoryName()).isEqualTo("__PR_CAT1__");
        assertThat(found.get().getSupplier().getCompanyName()).isEqualTo("__PR_SUP_JP__");
        assertThat(repository.findByIdWithCategoryAndSupplier(-999999)).isEmpty();

        // PR8: Sopra la media globale
        assertThat(repository.findProductsAboveAveragePrice())
                .extracting(Product::getId)
                .contains(-9104);

        // PR9: Riepilogo categorie con almeno 3 prodotti
        var summaries = repository.findCategorySummariesWithMinimumProducts(3L);
        assertThat(summaries)
                .filteredOn(s -> s.getCategoryId() < 0)
                .extracting(CategoryProductSummary::getCategoryId, CategoryProductSummary::getProductCount)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(-9101, 3L));

    }
}
