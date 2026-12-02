package org.generation.italy.javita158.pizzeria.abstractfactory.factories;

import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Arancino;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pasta;
import org.generation.italy.javita158.pizzeria.abstractfactory.foods.Pizza;
import org.generation.italy.javita158.pizzeria.abstractfactory.catania.ArancinoCatanese;
import org.generation.italy.javita158.pizzeria.abstractfactory.catania.MelanzanaPizza;
import org.generation.italy.javita158.pizzeria.abstractfactory.catania.NormaPasta;

public class CataniaFoodFactory extends AbstractFoodFactory{
    @Override
    public Arancino createArancino() {
        return new ArancinoCatanese();
    }

    @Override
    public Pizza createPizza() {
        return new MelanzanaPizza();
    }

    @Override
    public Pasta createPasta() {
        return new NormaPasta();
    }
}
