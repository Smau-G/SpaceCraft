package dev.spacecraft.universe;

/** O que um aparelho mediria no mundo. É isto que decide os bichos, as plantas e as formações. Temperaturas em °C, o2 em %. */
public record Conditions(double gravity, double pressure, double temperature, double day, double night, double o2,
                         int radiation, double wind, String star, boolean sea) {
    /** Lê uma medida pelo nome usado em condicoes.json. */
    double value(String key) {
        return switch (key) {
            case "gravity" -> gravity;
            case "pressure" -> pressure;
            case "temperature" -> temperature;
            case "day" -> day;
            case "night" -> night;
            case "swing" -> day - night;
            case "o2" -> o2;
            case "radiation" -> radiation;
            case "wind" -> wind;
            default -> throw new IllegalArgumentException("Medida desconhecida: " + key);
        };
    }
}
