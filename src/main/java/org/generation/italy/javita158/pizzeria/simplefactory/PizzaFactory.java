package org.generation.italy.javita158.pizzeria.simplefactory;

public class PizzaFactory {

    public static Pizza createPizza(String flavour){
        return switch (flavour.toLowerCase()) {
            case "margherita" -> new MargheritaPizza();
            case "boscaiola" -> new BoscaiolaPizza();
            case "hawaian" -> new HawaianPizza();
            default -> throw new IllegalArgumentException("Non esiste questo gusto: " + flavour);
        };
    }
}
