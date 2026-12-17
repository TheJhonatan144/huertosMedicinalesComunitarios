package ec.edu.epn.huertos.gamificacion.aplicacion;

public record FilaRankingInterno(int posicion, Long integranteId, String nombre,
                                  String nivel, long puntos, boolean esMiFila) { }
