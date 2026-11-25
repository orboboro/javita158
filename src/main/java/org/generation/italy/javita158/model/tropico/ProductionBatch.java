package org.generation.italy.javita158.model.tropico;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Modello della tabella production_batch, mappato per Hibernate. */
@Entity
@Table(name = "production_batch", schema = "public")
public class ProductionBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "production_batch_id_generator")
    @SequenceGenerator(name = "production_batch_id_generator", sequenceName = "production_batch_id_seq",
            schema = "public", allocationSize = 1)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "building_id")
    private Building building;

    @Column(name = "production_date")
    private LocalDate productionDate;

    @Column(name = "amount")
    private Integer amount;

    @Column(name = "market_value", precision = 10, scale = 2)
    private BigDecimal marketValue;

    public ProductionBatch() {
    }

    public ProductionBatch(
            Integer id,
            Building building,
            LocalDate productionDate,
            Integer amount,
            BigDecimal marketValue) {
        this.id = id;
        this.building = building;
        this.productionDate = productionDate;
        this.amount = amount;
        this.marketValue = marketValue;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Building getBuilding() {
        return building;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public LocalDate getProductionDate() {
        return productionDate;
    }

    public void setProductionDate(LocalDate productionDate) {
        this.productionDate = productionDate;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public BigDecimal getMarketValue() {
        return marketValue;
    }

    public void setMarketValue(BigDecimal marketValue) {
        this.marketValue = marketValue;
    }
}
