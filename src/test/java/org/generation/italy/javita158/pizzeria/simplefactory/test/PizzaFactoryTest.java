package org.generation.italy.javita158.pizzeria.simplefactory.test;

import org.generation.italy.javita158.pizzeria.simplefactory.*;
import org.junit.jupiter.api.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.jupiter.api.Assertions.*;

class PizzaFactoryTest {

    @Test
    void testCreateMargheritaPizza() {
        Pizza pizza = PizzaFactory.createPizza("margherita");
        assertNotNull(pizza);
        assertInstanceOf(MargheritaPizza.class, pizza);
    }


    @Test
    void testCreateBoscaiolaPizza() {
        // Adatta la stringa ("boscaiola" o "salsiccia e funghi") a quella usata nel tuo switch
        Pizza pizza = PizzaFactory.createPizza("boscaiola");
        assertNotNull(pizza);
        assertInstanceOf(BoscaiolaPizza.class, pizza);
    }

    @Test
    void testCreateHawaiianPizza() {
        // Adatta la stringa ("hawaiian" o "ananas") a quella usata nel tuo switch
        Pizza pizza = PizzaFactory.createPizza("hawaian");
        assertNotNull(pizza);
        assertInstanceOf(HawaianPizza.class, pizza);
    }

    @Test
    void testFlavourSconosciutoLanciaEccezione() {
        assertThrows(IllegalArgumentException.class, () -> {
            PizzaFactory.createPizza("quattro formaggi");
        });
    }
}
