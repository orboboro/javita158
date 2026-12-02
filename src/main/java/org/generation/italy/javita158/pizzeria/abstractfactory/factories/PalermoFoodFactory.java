package org.generation.italy.javita158.pizzeria.abstractfactory.factories;

import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Arancino;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pasta;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pizza;
import org.generation.italy.javita158.pizzeria.abstractfactory.palermo.Arancina;
import org.generation.italy.javita158.pizzeria.abstractfactory.palermo.CalamariPasta;
import org.generation.italy.javita158.pizzeria.abstractfactory.palermo.Sfincione;

public class PalermoFoodFactory extends AbstractFoodFactory{
    @Override
    public Arancino createArancino() {
        return new Arancina();
    }

    @Override
    public Pizza createPizza() {
        return new Sfincione();
    }

    @Override
    public Pasta createPasta() {
        return new CalamariPasta();
    }
}
