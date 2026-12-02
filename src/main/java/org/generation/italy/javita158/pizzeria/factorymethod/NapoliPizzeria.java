package org.generation.italy.javita158.pizzeria.factorymethod;


import org.generation.italy.javita158.pizzeria.simplefactory.Pizza;

public class NapoliPizzeria extends AbstractPizzeria {
    @Override
    public Pizza createPizza() {
        return new NapoletanaPizza();
    }
}
