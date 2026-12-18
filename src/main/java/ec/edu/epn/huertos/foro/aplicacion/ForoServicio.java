package ec.edu.epn.huertos.foro.aplicacion;

import ec.edu.epn.huertos.autenticacion.aplicacion.AutorizacionServicio;
import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.autenticacion.dominio.Rol;
import ec.edu.epn.huertos.autenticacion.persistencia.UsuarioRepository;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.compartido.dominio.RecursoNoEncontradoException;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Decision;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Hilo;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Pagina;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Reporte;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Tema;
import ec.edu.epn.huertos.foro.persistencia.ForoRepository;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ForoServicio {
    private static final int POR_PAGINA = 20;
    private static final int LIMITE_DIARIO = 5;

    public enum CampoTema { TITULO, CONSULTA }

    public static final class CampoTemaInvalido extends ReglaNegocioException {
        private final CampoTema campo;

        private CampoTemaInvalido(CampoTema campo, String mensaje) {
            super(mensaje);
            this.campo = campo;
        }

        public CampoTema campo() {
            return campo;
        }
    }

    private final ForoRepository foro;
    private final UsuarioRepository usuarios;
    private final AutorizacionServicio autorizacion;

    public ForoServicio(ForoRepository foro, UsuarioRepository usuarios, AutorizacionServicio autorizacion) {
        this.foro = foro;
        this.usuarios = usuarios;
        this.autorizacion = autorizacion;
    }

    public Pagina<Tema> buscar(String consulta, int pagina) {
        int numero = Math.max(0, pagina);
        String texto = consulta == null ? "" : consulta.strip();
        if (texto.length() > 200 || texto.indexOf(0) >= 0) {
            throw new ReglaNegocioException("Usa hasta 200 caracteres para buscar un tema.");
        }
        return pagina(foro.buscar(texto, (long) numero * POR_PAGINA, POR_PAGINA + 1), numero);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Hilo hilo(long temaId) {
        Tema tema = foro.temaVisible(temaId).orElseThrow(ForoServicio::contenidoNoDisponible);
        return new Hilo(tema, foro.respuestasVisibles(temaId));
    }

    /**
     * Entrada para la publicación de temas. Llamar al generador desde fuera de esta transacción,
     * después de que se haya confirmado el guardado.
     */
    @Transactional
    public long publicarTema(UsuarioAutenticado usuario, String titulo, String texto) {
        long autor = cuenta(usuario);
        String tituloValidado = validarCampoTema(titulo, 10, 120, "El título", CampoTema.TITULO);
        String textoValidado = validarCampoTema(texto, 20, 2000, "La consulta", CampoTema.CONSULTA);
        // Dos publicaciones del mismo autor deben comprobar el cupo de forma consecutiva.
        if (usuarios.bloquearPorId(autor).filter(u -> u.isActivo()).isEmpty()) {
            throw new AccessDeniedException("La cuenta no está activa.");
        }
        ZonedDateTime ahora = ZonedDateTime.now(Fechas.ZONA);
        var hoy = ahora.toLocalDate();
        var inicio = hoy.atStartOfDay(Fechas.ZONA).toOffsetDateTime();
        var fin = hoy.plusDays(1).atStartOfDay(Fechas.ZONA).toOffsetDateTime();
        if (foro.temasPublicados(autor, inicio, fin) >= LIMITE_DIARIO) {
            throw new ReglaNegocioException("Puedes publicar hasta cinco temas por día. Tu cupo se renueva a medianoche en Ecuador.");
        }
        return foro.insertarTema(autor, tituloValidado, textoValidado, ahora.toOffsetDateTime());
    }

    @Transactional
    public void responder(UsuarioAutenticado usuario, long temaId, String texto) {
        long autor = cuentaVigente(usuario);
        String respuesta = validar(texto, 2, 2000, "La respuesta");
        exigirTemaVisible(temaId);
        foro.insertarRespuesta(temaId, autor, respuesta);
    }

    @Transactional
    public void reportar(UsuarioAutenticado usuario, long temaId, Long respuestaId, String motivo) {
        long autor = cuentaVigente(usuario);
        String motivoValidado = validar(motivo, 1, 500, "El motivo");
        exigirTemaVisible(temaId);
        if (respuestaId != null && !foro.respuestaVisible(temaId, respuestaId)) {
            throw contenidoNoDisponible();
        }
        foro.insertarReporte(temaId, respuestaId, autor, motivoValidado);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Pagina<Reporte> bandeja(UsuarioAutenticado usuario, int pagina) {
        revisor(usuario);
        int numero = Math.max(0, pagina);
        Pagina<Reporte> paginaReportes = pagina(foro.reportes((long) numero * POR_PAGINA, POR_PAGINA + 1), numero);
        if (paginaReportes.elementos().isEmpty()) {
            return paginaReportes;
        }
        var historial = foro.decisiones(paginaReportes.elementos().stream().map(Reporte::id).toList())
                .stream().collect(Collectors.groupingBy(Decision::reporteId));
        List<Reporte> reportes = paginaReportes.elementos().stream().map(r -> new Reporte(
                r.id(), r.titulo(), r.contenido(), r.respuesta(), r.visible(), r.temaVisible(),
                r.motivo(), r.informante(), r.creadoEn(), historial.getOrDefault(r.id(), List.of()))).toList();
        return new Pagina<>(reportes, numero, paginaReportes.siguiente());
    }

    @Transactional
    public void moderar(UsuarioAutenticado usuario, long reporteId, boolean visible) {
        long autor = revisor(usuario);
        var destino = foro.destinoReporte(reporteId).orElseThrow(ForoServicio::contenidoNoDisponible);
        // Serializa decisiones, respuestas y reportes que afectan al mismo hilo.
        foro.bloquearTema(destino.temaId()).orElseThrow(ForoServicio::contenidoNoDisponible);
        if (foro.actualizarVisibilidad(destino, visible)) {
            foro.registrarDecision(reporteId, autor, visible);
        }
    }

    private void exigirTemaVisible(long temaId) {
        if (!foro.bloquearTema(temaId).orElse(false)) {
            throw contenidoNoDisponible();
        }
    }

    private static long cuenta(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.isEnabled() || usuario.getId() == null) {
            throw new AccessDeniedException("Necesitas una cuenta activa.");
        }
        return usuario.getId();
    }

    private long cuentaVigente(UsuarioAutenticado usuario) {
        long id = cuenta(usuario);
        if (usuarios.findById(id).filter(u -> u.isActivo()).isEmpty()) {
            throw new AccessDeniedException("La cuenta no está activa.");
        }
        return id;
    }

    private long revisor(UsuarioAutenticado usuario) {
        long id = cuenta(usuario);
        autorizacion.exigirRol(id, Rol.ADMIN_MINISTERIO_SALUD);
        return id;
    }

    private static String validar(String valor, int minimo, int maximo, String campo) {
        String texto = valor == null ? "" : valor.strip();
        int longitud = texto.codePointCount(0, texto.length());
        if (longitud < minimo || longitud > maximo || texto.indexOf(0) >= 0) {
            throw new ReglaNegocioException(campo + " debe tener entre " + minimo + " y " + maximo + " caracteres.");
        }
        return texto;
    }

    private static String validarCampoTema(String valor, int minimo, int maximo, String etiqueta, CampoTema campo) {
        try {
            return validar(valor, minimo, maximo, etiqueta);
        } catch (ReglaNegocioException e) {
            throw new CampoTemaInvalido(campo, e.getMessage());
        }
    }

    private static RecursoNoEncontradoException contenidoNoDisponible() {
        return new RecursoNoEncontradoException("El contenido solicitado no está disponible.");
    }

    private static <T> Pagina<T> pagina(List<T> resultados, int numero) {
        return new Pagina<>(List.copyOf(resultados.subList(0, Math.min(POR_PAGINA, resultados.size()))),
                numero, resultados.size() > POR_PAGINA && numero < Integer.MAX_VALUE);
    }
}
