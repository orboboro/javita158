package org.generation.italy.javita158.pizzeria.factorymethod;

import org.generation.italy.javita158.pizzeria.simplefactory.Pizza;

public class NapoletanaPizza implements Pizza {
    @Override
    public String getDescription() {
        return "Pizza Napoletana: Soffice con cornicione alto";
    }
}
