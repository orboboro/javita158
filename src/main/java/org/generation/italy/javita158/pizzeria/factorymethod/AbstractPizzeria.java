package org.generation.italy.javita158.pizzeria.factorymethod;

import org.generation.italy.javita158.pizzeria.simplefactory.Pizza;

public abstract class AbstractPizzeria {
    private final static int MAX_PLACES = 50;
    private static int remainingPlaces = MAX_PLACES;

    public boolean prenotaPosti(int prenotazione){
        if(prenotazione <= remainingPlaces){
            remainingPlaces -= prenotazione;
            return true;
        }
        return false;
    }

    public abstract Pizza createPizza();
}
