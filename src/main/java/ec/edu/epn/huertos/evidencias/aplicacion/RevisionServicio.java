package ec.edu.epn.huertos.evidencias.aplicacion;
import ec.edu.epn.huertos.actividades.aplicacion.DetalleActividad;
import ec.edu.epn.huertos.actividades.aplicacion.DetalleActividadServicio;
import ec.edu.epn.huertos.actividades.dominio.Actividad;
import ec.edu.epn.huertos.actividades.persistencia.ActividadParticipanteRepository;
import ec.edu.epn.huertos.actividades.persistencia.ActividadRepository;
import ec.edu.epn.huertos.autenticacion.aplicacion.AutorizacionServicio;
import ec.edu.epn.huertos.autenticacion.dominio.Rol;
import ec.edu.epn.huertos.autenticacion.dominio.Usuario;
import ec.edu.epn.huertos.autenticacion.persistencia.UsuarioRepository;
import ec.edu.epn.huertos.compartido.dominio.ConflictoException;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.compartido.dominio.RecursoNoEncontradoException;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.comunidades.aplicacion.ComunidadServicio;
import ec.edu.epn.huertos.comunidades.dominio.Comunidad;
import ec.edu.epn.huertos.evidencias.dominio.EnvioEvidencia;
import ec.edu.epn.huertos.evidencias.dominio.EstadoRevision;
import ec.edu.epn.huertos.evidencias.dominio.Revision;
import ec.edu.epn.huertos.evidencias.persistencia.EnvioEvidenciaRepository;
import ec.edu.epn.huertos.evidencias.persistencia.RevisionRepository;
import ec.edu.epn.huertos.gamificacion.aplicacion.GamificacionServicio;
import ec.edu.epn.huertos.gamificacion.aplicacion.LogrosServicio;
import ec.edu.epn.huertos.misiones.aplicacion.MisionServicio;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso del administrador de evidencias. La decisión, su historial y la recompensa se resuelven
 * en una sola transacción. El bloqueo del envío impide revisar dos veces la misma evidencia;
 * el de la comunidad serializa las aprobaciones que calculan logros compartidos.
 */
@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class RevisionServicio {

    private final AutorizacionServicio autorizacion;
    private final ComunidadServicio comunidades;
    private final ActividadRepository actividades;
    private final ActividadParticipanteRepository participantes;
    private final EnvioEvidenciaRepository envios;
    private final RevisionRepository revisiones;
    private final UsuarioRepository usuarios;
    private final GamificacionServicio gamificacion;
    private final DetalleActividadServicio detalles;
    private final MisionServicio misiones;
    private final LogrosServicio logros;

    public RevisionServicio(AutorizacionServicio autorizacion, ComunidadServicio comunidades,
                            ActividadRepository actividades, ActividadParticipanteRepository participantes,
                            EnvioEvidenciaRepository envios, RevisionRepository revisiones, UsuarioRepository usuarios,
                            GamificacionServicio gamificacion, DetalleActividadServicio detalles,
                            MisionServicio misiones, LogrosServicio logros) {
        this.autorizacion = autorizacion;
        this.comunidades = comunidades;
        this.actividades = actividades;
        this.participantes = participantes;
        this.envios = envios;
        this.revisiones = revisiones;
        this.usuarios = usuarios;
        this.gamificacion = gamificacion;
        this.detalles = detalles;
        this.misiones = misiones;
        this.logros = logros;
    }

    public record ItemBandeja(Long envioId, Long actividadId, String comunidad, String tipo, String registradaPor,
                              int numeroEnvio, String enviadoEn, int participantes) {
    }

    public record DetalleRevision(Long envioId, EstadoRevision estadoEnvio, int numeroEnvio, String tipoContenido, DetalleActividad actividad) {
    }

    public record ItemHistorial(Long actividadId, Long envioId, String comunidad, String tipo, int numeroEnvio,
                                EstadoRevision decision, String observaciones, String revisadaEn) {
    }

    public record Resultado(EstadoRevision decision, boolean recompensaGenerada) {
    }

    @Transactional(readOnly = true)
    public List<ItemBandeja> bandeja(Long revisorId) {
        autorizacion.exigirRol(revisorId, Rol.ADMIN_MINISTERIO_SALUD);
        List<Long> asignadas = comunidades.comunidadesAsignadas(revisorId);
        if (asignadas.isEmpty()) {
            return List.of();
        }
        List<EnvioEvidencia> pendientes = envios.pendientesDeComunidades(asignadas);
        Map<Long, Actividad> porId = actividades.findAllById(pendientes.stream().map(EnvioEvidencia::getActividadId).toList())
                .stream().collect(Collectors.toMap(Actividad::getId, Function.identity()));
        return pendientes.stream()
                .filter(e -> !porId.get(e.getActividadId()).getRegistradaPor().equals(revisorId))
                .map(e -> {
                    Actividad a = porId.get(e.getActividadId());
                    String registrante = usuarios.findById(a.getRegistradaPor()).map(Usuario::getNombreCompleto).orElse("");
                    return new ItemBandeja(e.getId(), a.getId(), comunidades.comunidad(a.getComunidadId()).getNombre(),
                            a.getTipo().etiqueta(), registrante, e.getNumero(), Fechas.hora(e.getEnviadoEn()),
                            (int) participantes.countByActividadId(a.getId()));
                }).toList();
    }

    @Transactional(readOnly = true)
    public DetalleRevision detalle(Long revisorId, Long envioId) {
        autorizacion.exigirRol(revisorId, Rol.ADMIN_MINISTERIO_SALUD);
        EnvioEvidencia envio = envios.findById(envioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El envío no existe."));
        Actividad actividad = actividadRevisable(revisorId, envio);
        DetalleActividad detalle = detalles.construir(actividad);
        String tipo = detalle.envios().stream().filter(e -> e.id().equals(envioId))
                .map(DetalleActividad.EnvioVista::tipoContenido).findFirst().orElse("image/jpeg");
        return new DetalleRevision(envio.getId(), envio.getEstado(), envio.getNumero(), tipo, detalle);
    }

    @Transactional(readOnly = true)
    public List<ItemHistorial> historial(Long revisorId) {
        autorizacion.exigirRol(revisorId, Rol.ADMIN_MINISTERIO_SALUD);
        return revisiones.findByRevisorIdOrderByRevisadaEnDesc(revisorId).stream().map(r -> {
            EnvioEvidencia envio = envios.findById(r.getEnvioId()).orElseThrow();
            Actividad a = actividades.findById(envio.getActividadId()).orElseThrow();
            Comunidad c = comunidades.comunidad(a.getComunidadId());
            return new ItemHistorial(a.getId(), envio.getId(), c.getNombre(), a.getTipo().etiqueta(), envio.getNumero(),
                    r.getDecision(), r.getObservaciones(), Fechas.hora(r.getRevisadaEn()));
        }).toList();
    }

    /**
     * Aprueba o rechaza un envío. Un segundo intento sobre el mismo envío (doble clic, reintento o
     * revisor concurrente) recibe {@link ConflictoException} y no produce ningún efecto.
     */
    @Transactional
    public Resultado decidir(Long revisorId, Long envioId, EstadoRevision decision, String observaciones) {
        autorizacion.exigirRol(revisorId, Rol.ADMIN_MINISTERIO_SALUD);
        if (decision != EstadoRevision.APROBADA && decision != EstadoRevision.RECHAZADA) {
            throw new ReglaNegocioException("La decisión debe ser aprobar o rechazar.");
        }
        if (decision == EstadoRevision.APROBADA) {
            Long comunidadId = envios.buscarComunidadId(envioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("El envío no existe."));
            exigirRevisorAsignado(revisorId, comunidadId);
            // La eliminación de una comunidad toma este mismo bloqueo antes de tocar sus envíos.
            comunidades.bloquearParaAprobarEvidencia(comunidadId);
        }
        EnvioEvidencia envio = envios.bloquearPorId(envioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El envío no existe."));
        Actividad actividad = actividadRevisable(revisorId, envio);
        if (envio.getEstado() != EstadoRevision.PENDIENTE) {
            throw new ConflictoException("Este envío ya fue revisado; no se puede decidir de nuevo.");
        }
        if (decision == EstadoRevision.RECHAZADA && (observaciones == null || observaciones.isBlank())) {
            throw new ReglaNegocioException("Para rechazar una evidencia debes escribir observaciones.");
        }

        revisiones.save(new Revision(envio.getId(), revisorId, decision, observaciones));
        envio.aplicarDecision(decision);
        actividad.aplicarDecision(decision);
        // Los triggers de recompensas consultan el estado persistido de la actividad: se vuelca antes de otorgar.
        actividades.flush();
        boolean recompensa = decision == EstadoRevision.APROBADA && gamificacion.otorgar(actividad);
        if (actividad.getMisionHuertoId() != null) {
            misiones.completarPorActividad(actividad.getId(), decision == EstadoRevision.APROBADA);
        }
        if (decision == EstadoRevision.APROBADA) {
            // Las consultas de logros leen la misión y la actividad ya guardadas.
            revisiones.flush();
            logros.registrarAprobacion(actividad);
        }
        revisiones.flush();
        return new Resultado(decision, recompensa);
    }

    /** Exige comunidad asignada y prohíbe la autorrevisión. */
    private Actividad actividadRevisable(Long revisorId, EnvioEvidencia envio) {
        Actividad actividad = actividades.findById(envio.getActividadId())
                .orElseThrow(() -> new RecursoNoEncontradoException("La actividad no existe."));
        exigirRevisorAsignado(revisorId, actividad.getComunidadId());
        if (actividad.getRegistradaPor().equals(revisorId)) {
            throw new AccessDeniedException("Un revisor no puede revisar actividades registradas por él mismo");
        }
        return actividad;
    }

    private void exigirRevisorAsignado(Long revisorId, Long comunidadId) {
        if (!comunidades.revisorAsignado(revisorId, comunidadId)) {
            throw new AccessDeniedException("La comunidad no está asignada a este revisor");
        }
    }
}
