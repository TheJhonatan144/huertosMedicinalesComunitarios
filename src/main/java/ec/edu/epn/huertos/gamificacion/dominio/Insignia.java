package ec.edu.epn.huertos.gamificacion.dominio;

/** Las cinco insignias de RF-GAM-11. Las individuales las gana cada integrante; las comunitarias, la comunidad. */
public enum Insignia {
    PRIMERA_SIEMBRA(Ambito.INDIVIDUAL, "Primera siembra", "Participa en una siembra aprobada.", "semilla"),
    PRIMERA_COSECHA(Ambito.INDIVIDUAL, "Primera cosecha", "Participa en una cosecha aprobada.", "cesta"),
    DIEZ_ACTIVIDADES(Ambito.INDIVIDUAL, "Diez actividades", "Participa en 10 actividades aprobadas.", "diez"),
    RUTA_COMPLETA(Ambito.COMUNITARIA, "Ruta completa", "Completen las nueve misiones de inicio.", "ruta"),
    SEMANA_CONSTANTE(Ambito.COMUNITARIA, "Semana constante", "Rieguen siete días seguidos.", "llama");

    /** Actividades aprobadas que pide «Diez actividades». */
    public static final int ACTIVIDADES_PARA_DIEZ = 10;

    public enum Ambito { INDIVIDUAL, COMUNITARIA }

    private final Ambito ambito;
    private final String titulo;
    private final String condicion;
    private final String icono;

    Insignia(Ambito ambito, String titulo, String condicion, String icono) {
        this.ambito = ambito;
        this.titulo = titulo;
        this.condicion = condicion;
        this.icono = icono;
    }

    public Ambito ambito() { return ambito; }
    public String titulo() { return titulo; }
    public String condicion() { return condicion; }
    /** Nombre del dibujo en /img/juego/insignias. */
    public String icono() { return icono; }
}
