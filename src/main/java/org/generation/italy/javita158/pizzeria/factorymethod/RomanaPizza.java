package org.generation.italy.javita158.pizzeria.factorymethod;

import org.generation.italy.javita158.pizzeria.simplefactory.Pizza;

public class RomanaPizza implements Pizza {
    @Override
    public String getDescription() {
        return "Pizza Romana: Bassa e scrocchiarella";
    }
}
