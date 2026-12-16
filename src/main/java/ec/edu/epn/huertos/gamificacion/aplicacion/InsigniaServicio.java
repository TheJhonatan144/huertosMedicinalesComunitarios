package ec.edu.epn.huertos.gamificacion.aplicacion;
import ec.edu.epn.huertos.actividades.dominio.Actividad;
import ec.edu.epn.huertos.actividades.dominio.ActividadParticipante;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.actividades.persistencia.ActividadParticipanteRepository;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.evidencias.dominio.EstadoRevision;
import ec.edu.epn.huertos.gamificacion.dominio.Insignia;
import ec.edu.epn.huertos.gamificacion.dominio.InsigniaOtorgada;
import ec.edu.epn.huertos.gamificacion.dominio.Racha;
import ec.edu.epn.huertos.gamificacion.persistencia.InsigniaOtorgadaRepository;
import ec.edu.epn.huertos.huertos.persistencia.HuertoRepository;
import ec.edu.epn.huertos.misiones.aplicacion.MisionServicio;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Evalúa las condiciones de las insignias después de cada aprobación y arma la vitrina de cada panel. */
@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class InsigniaServicio {

    private final InsigniaOtorgadaRepository otorgadas;
    private final ActividadParticipanteRepository participantes;
    private final MisionServicio misiones;
    private final RachaServicio rachas;
    private final HuertoRepository huertos;

    public InsigniaServicio(InsigniaOtorgadaRepository otorgadas, ActividadParticipanteRepository participantes,
                            MisionServicio misiones, RachaServicio rachas, HuertoRepository huertos) {
        this.otorgadas = otorgadas;
        this.participantes = participantes;
        this.misiones = misiones;
        this.rachas = rachas;
        this.huertos = huertos;
    }

    /**
     * Otorga las insignias que la actividad aprobada haya desbloqueado. Debe ejecutarse en la transacción de la
     * aprobación y con la actividad ya guardada como aprobada. Una insignia ya obtenida no se vuelve a otorgar.
     */
    @Transactional
    public void evaluarTras(Actividad actividad) {
        if (actividad.getEstado() != EstadoRevision.APROBADA) {
            throw new IllegalStateException("Solo una actividad aprobada otorga insignias");
        }
        Long comunidadId = actividad.getComunidadId();
        for (ActividadParticipante p : participantes.findByActividadId(actividad.getId())) {
            Long integranteId = p.getIntegranteId();
            if (actividad.getTipo() == TipoActividad.SIEMBRA) otorgarIndividual(Insignia.PRIMERA_SIEMBRA, comunidadId, integranteId);
            if (actividad.getTipo() == TipoActividad.COSECHA) otorgarIndividual(Insignia.PRIMERA_COSECHA, comunidadId, integranteId);
            if (participantes.contarPorEstado(integranteId, EstadoRevision.APROBADA) >= Insignia.ACTIVIDADES_PARA_DIEZ)
                otorgarIndividual(Insignia.DIEZ_ACTIVIDADES, comunidadId, integranteId);
        }
        if (misiones.rutaCompleta(actividad.getHuertoId())) {
            otorgadas.otorgarComunitaria(Insignia.RUTA_COMPLETA.name(), comunidadId);
        }
        if (rachas.de(comunidadId, Fechas.hoy()).mereceBono()) {
            otorgadas.otorgarComunitaria(Insignia.SEMANA_CONSTANTE.name(), comunidadId);
        }
    }

    private void otorgarIndividual(Insignia insignia, Long comunidadId, Long integranteId) {
        otorgadas.otorgarIndividual(insignia.name(), comunidadId, integranteId);
    }

    /** Insignias individuales del integrante, en el orden de RF-GAM-11. */
    @Transactional(readOnly = true)
    public List<InsigniaVista> individuales(Long integranteId) {
        Map<Insignia, InsigniaOtorgada> ganadas = otorgadas.findByIntegranteId(integranteId).stream()
                .collect(Collectors.toMap(InsigniaOtorgada::getCodigo, Function.identity()));
        long aprobadas = participantes.contarPorEstado(integranteId, EstadoRevision.APROBADA);
        return delAmbito(Insignia.Ambito.INDIVIDUAL, ganadas, i -> i == Insignia.DIEZ_ACTIVIDADES
                ? Math.min(aprobadas, Insignia.ACTIVIDADES_PARA_DIEZ) + " de " + Insignia.ACTIVIDADES_PARA_DIEZ
                        + " actividades aprobadas" : "Todavía no hay una aprobada");
    }

    /** Insignias de toda la comunidad, con lo que le falta para las pendientes. */
    @Transactional(readOnly = true)
    public List<InsigniaVista> comunitarias(Long comunidadId) {
        Map<Insignia, InsigniaOtorgada> ganadas = otorgadas.findByComunidadIdAndIntegranteIdIsNull(comunidadId).stream()
                .collect(Collectors.toMap(InsigniaOtorgada::getCodigo, Function.identity()));
        String ruta = huertos.findByComunidadId(comunidadId).map(h -> misiones.progresoRuta(h.getId()))
                .map(r -> r.completadas() + " de " + r.total() + " misiones de inicio").orElse("");
        Racha racha = rachas.de(comunidadId);
        String constancia = "Racha actual: " + racha.actual() + " de " + Racha.DIAS_PARA_BONO + " días";
        return delAmbito(Insignia.Ambito.COMUNITARIA, ganadas,
                i -> i == Insignia.RUTA_COMPLETA ? ruta : constancia);
    }

    private List<InsigniaVista> delAmbito(Insignia.Ambito ambito, Map<Insignia, InsigniaOtorgada> ganadas,
                                          Function<Insignia, String> avance) {
        List<InsigniaVista> lista = new ArrayList<>();
        for (Insignia i : Arrays.stream(Insignia.values()).filter(x -> x.ambito() == ambito).toList()) {
            InsigniaOtorgada g = ganadas.get(i);
            lista.add(new InsigniaVista(i.name(), i.titulo(), i.condicion(), i.icono(), g != null,
                    g == null ? null : Fechas.dia(g.getOtorgadaEn().atZone(Fechas.ZONA).toLocalDate()),
                    g != null && !g.isVista(), g == null ? avance.apply(i) : null));
        }
        return lista;
    }

    /** El participante ya vio el aviso de sus insignias nuevas. */
    @Transactional
    public void marcarVistasDeIntegrante(Long integranteId) {
        otorgadas.marcarVistasDeIntegrante(integranteId);
    }

    /** El gestor ya vio el aviso de las insignias comunitarias nuevas. */
    @Transactional
    public void marcarVistasDeComunidad(Long comunidadId) {
        otorgadas.marcarVistasDeComunidad(comunidadId);
    }
}
