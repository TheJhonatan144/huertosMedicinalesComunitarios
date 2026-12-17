package ec.edu.epn.huertos.lunar.dominio;

/**
 * Las ocho fases que se muestran en el calendario. Cuatro son principales (un instante preciso del
 * ciclo) y cuatro son intermedias (los días entre dos principales).
 */
public enum FaseLunar {
    NUEVA("Luna nueva", PeriodoLunar.NUEVA, true),
    CRECIENTE("Luna creciente", PeriodoLunar.CRECIENTE, false),
    CUARTO_CRECIENTE("Cuarto creciente", PeriodoLunar.CRECIENTE, true),
    GIBOSA_CRECIENTE("Gibosa creciente", PeriodoLunar.CRECIENTE, false),
    LLENA("Luna llena", PeriodoLunar.LLENA, true),
    GIBOSA_MENGUANTE("Gibosa menguante", PeriodoLunar.MENGUANTE, false),
    CUARTO_MENGUANTE("Cuarto menguante", PeriodoLunar.MENGUANTE, true),
    MENGUANTE("Luna menguante", PeriodoLunar.MENGUANTE, false);

    private final String nombre;
    private final PeriodoLunar periodo;
    private final boolean principal;

    FaseLunar(String nombre, PeriodoLunar periodo, boolean principal) {
        this.nombre = nombre;
        this.periodo = periodo;
        this.principal = principal;
    }

    public String nombre() {
        return nombre;
    }

    /** Nombre abreviado para las celdas del calendario. */
    public String nombreCorto() {
        return nombre.replace("Luna ll", "Ll").replace("Luna n", "N")
                .replace("creciente", "crec.").replace("menguante", "meng.");
    }

    public PeriodoLunar periodo() {
        return periodo;
    }

    public boolean principal() {
        return principal;
    }

    /** Posición de una fase principal dentro del ciclo (0, 0.25, 0.5 o 0.75). */
    public double posicionEnCiclo() {
        if (!principal) throw new IllegalStateException(name() + " no es una fase principal");
        return ordinal() / 8.0;
    }
}
