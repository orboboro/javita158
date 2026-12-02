package org.generation.italy.javita158.pizzeria.abstractfactory.factories;

import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Arancino;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pasta;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pizza;

public abstract class AbstractFoodFactory {
    public abstract Arancino createArancino();

    public abstract Pizza createPizza();

    public abstract Pasta createPasta();
}
