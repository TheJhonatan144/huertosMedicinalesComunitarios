package ec.edu.epn.huertos.lunar.dominio;

/**
 * Los cuatro periodos con los que el saber tradicional agrupa el ciclo lunar. Las labores del
 * huerto se registran por periodo, no por cada una de las ocho fases.
 */
public enum PeriodoLunar {
    NUEVA("Luna nueva"),
    CRECIENTE("Luna creciente"),
    LLENA("Luna llena"),
    MENGUANTE("Luna menguante");

    private final String nombre;

    PeriodoLunar(String nombre) {
        this.nombre = nombre;
    }

    public String nombre() {
        return nombre;
    }
}
