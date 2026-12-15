package ec.edu.epn.huertos.misiones.aplicacion;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.misiones.dominio.EstadoMision;
import ec.edu.epn.huertos.misiones.dominio.MisionHuerto;
import ec.edu.epn.huertos.misiones.dominio.MisionPlantilla;
import ec.edu.epn.huertos.misiones.dominio.RecurrenciaMision;
import ec.edu.epn.huertos.misiones.persistencia.MisionDependenciaRepository;
import ec.edu.epn.huertos.misiones.persistencia.MisionHuertoRepository;
import ec.edu.epn.huertos.misiones.persistencia.MisionPlantillaRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orquesta el ciclo de vida de las misiones de cada huerto: la ruta de inicio (se hace una vez) y los retos
 * periódicos, que vuelven a abrirse cada día, semana o mes con una fila por periodo.
 */
@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class MisionServicio {
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", new Locale("es", "EC"));

    private final MisionPlantillaRepository plantillas;
    private final MisionHuertoRepository misiones;
    private final MisionDependenciaRepository dependenciasRepo;

    public MisionServicio(MisionPlantillaRepository plantillas, MisionHuertoRepository misiones, MisionDependenciaRepository dependenciasRepo) {
        this.plantillas = plantillas; this.misiones = misiones; this.dependenciasRepo = dependenciasRepo;
    }

    @Transactional
    public void crearParaHuerto(Long huertoId) {
        crearParaHuerto(huertoId, Fechas.hoy());
    }

    @Transactional
    public void crearParaHuerto(Long huertoId, LocalDate hoy) {
        if (!misiones.existsByHuertoIdAndPeriodo(huertoId, RecurrenciaMision.PERIODO_UNICO)) {
            for (MisionPlantilla plantilla : plantillas.findByActivaTrueOrderByOrdenAsc()) {
                if (plantilla.getRecurrencia().periodica()) continue;
                boolean bloqueada = dependenciasRepo.tieneDependencias(plantilla.getId());
                misiones.save(new MisionHuerto(huertoId, plantilla.getId(),
                        bloqueada ? EstadoMision.BLOQUEADA : EstadoMision.DISPONIBLE));
            }
        }
        abrirPeriodos(huertoId, hoy);
    }

    /** Abre el reto del periodo en curso de cada plantilla periódica. Es idempotente. */
    @Transactional
    public void abrirPeriodos(Long huertoId, LocalDate hoy) {
        for (MisionPlantilla plantilla : plantillas.findByActivaTrueOrderByOrdenAsc()) {
            if (!plantilla.getRecurrencia().periodica()) continue;
            LocalDate periodo = plantilla.getRecurrencia().inicioPeriodo(hoy);
            dependenciasRepo.descartarPeriodosSinUsar(huertoId, plantilla.getId(), periodo);
            dependenciasRepo.abrirPeriodo(huertoId, plantilla.getId(), periodo);
        }
    }

    public record RecompensaMision(int puntosIndividuales, int puntosComunitarios, int progreso) {}

    /**
     * Misión o reto tal como lo ve el gestor. {@code recurrencia} es nula en la ruta de inicio; {@code periodo}
     * describe el periodo del reto y {@code vuelveEl} cuándo se abre el siguiente (solo si está en espera).
     */
    public record MisionVista(Long id, String codigo, String titulo, String descripcion, String tipo,
                              int puntosIndividuales, int puntosComunitarios, EstadoMision estado, Long actividadId,
                              String recurrencia, String periodo, String vuelveEl) {
        public boolean periodica() { return recurrencia != null; }
    }

    @Transactional
    public List<MisionVista> listarParaHuerto(Long huertoId) {
        return listarParaHuerto(huertoId, Fechas.hoy());
    }

    @Transactional
    public List<MisionVista> listarParaHuerto(Long huertoId, LocalDate hoy) {
        abrirPeriodos(huertoId, hoy);
        Map<Long, MisionPlantilla> porId = plantillas.findAll().stream()
                .collect(Collectors.toMap(MisionPlantilla::getId, p -> p));
        return misiones.findByHuertoIdOrderByIdAsc(huertoId).stream()
                .filter(m -> vigente(m, porId.get(m.getPlantillaId()).getRecurrencia(), hoy))
                .map(m -> vista(m, porId.get(m.getPlantillaId()), hoy)).toList();
    }

    /** Un reto de un periodo pasado solo sigue visible si tiene una evidencia por corregir o por revisar. */
    private boolean vigente(MisionHuerto m, RecurrenciaMision recurrencia, LocalDate hoy) {
        if (!recurrencia.periodica() || m.getPeriodo().equals(recurrencia.inicioPeriodo(hoy))) return true;
        return m.getActividadId() != null
                && (m.getEstado() == EstadoMision.EN_REVISION || m.getEstado() == EstadoMision.DISPONIBLE);
    }

    private MisionVista vista(MisionHuerto m, MisionPlantilla p, LocalDate hoy) {
        RecurrenciaMision r = p.getRecurrencia();
        boolean periodica = r.periodica();
        String vuelve = periodica && m.getEstado() == EstadoMision.ENFRIAMIENTO
                ? Fechas.dia(r.siguientePeriodo(m.getPeriodo())) : null;
        return new MisionVista(m.getId(), p.getCodigo(), p.getTitulo(), p.getDescripcion(),
                p.getTipoActividad().etiqueta(), p.getPuntosIndividuales(), p.getPuntosComunitarios(), m.getEstado(),
                m.getActividadId(), periodica ? r.name() : null, periodica ? textoPeriodo(r, m.getPeriodo(), hoy) : null,
                vuelve);
    }

    private String textoPeriodo(RecurrenciaMision r, LocalDate periodo, LocalDate hoy) {
        return switch (r) {
            case DIARIA -> periodo.equals(hoy) ? "Hoy" : Fechas.dia(periodo);
            case SEMANAL -> "Semana del " + DIA_MES.format(periodo) + " al " + DIA_MES.format(r.finPeriodo(periodo));
            case MENSUAL -> MES.format(periodo);
            case UNICA -> "";
        };
    }

    @Transactional(readOnly = true)
    public MisionVista detalleDisponible(Long misionHuertoId, Long huertoId) {
        MisionHuerto m = misiones.findByIdAndHuertoId(misionHuertoId, huertoId)
                .orElseThrow(() -> new ReglaNegocioException("La misión no pertenece a este huerto."));
        MisionPlantilla p = plantillas.findById(m.getPlantillaId()).orElseThrow();
        return new MisionVista(m.getId(), p.getCodigo(), p.getTitulo(), p.getDescripcion(),
                p.getTipoActividad().name(), p.getPuntosIndividuales(), p.getPuntosComunitarios(), m.getEstado(), m.getActividadId(),
                p.getRecurrencia().periodica() ? p.getRecurrencia().name() : null, null, null);
    }

    @Transactional(readOnly = true)
    public void exigirDisponible(Long misionHuertoId, Long huertoId, TipoActividad tipo) {
        exigirDisponible(misionHuertoId, huertoId, tipo, null, Fechas.hoy());
    }

    /**
     * La misión debe estar disponible, ser del tipo pedido y, si es un reto periódico, del periodo en curso y con
     * la actividad hecha dentro de él (una aprobación tardía cuenta para el periodo en que se hizo, no para el de
     * la revisión).
     */
    @Transactional(readOnly = true)
    public void exigirDisponible(Long misionHuertoId, Long huertoId, TipoActividad tipo, LocalDate fecha, LocalDate hoy) {
        Long plantillaId;
        try {
            plantillaId = dependenciasRepo.plantillaDisponible(misionHuertoId, huertoId);
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            throw new ReglaNegocioException("La misión no pertenece a este huerto o todavía no está disponible.");
        }
        MisionPlantilla plantilla = plantillas.findById(plantillaId).orElseThrow();
        if (plantilla.getTipoActividad() != tipo)
            throw new ReglaNegocioException("El tipo de actividad no corresponde a esta misión.");
        MisionHuerto mision = misiones.findById(misionHuertoId).orElseThrow();
        RecurrenciaMision recurrencia = plantilla.getRecurrencia();
        if (recurrencia.periodica() && !mision.getPeriodo().equals(recurrencia.inicioPeriodo(hoy)))
            throw new ReglaNegocioException("Este reto ya terminó: abre el del periodo actual.");
        if (fecha != null) exigirFechaEnPeriodo(mision, recurrencia, fecha);
    }

    /** Para editar o reenviar: la fecha de la actividad sigue dentro del periodo del reto. */
    @Transactional(readOnly = true)
    public void exigirFechaEnPeriodo(Long misionHuertoId, LocalDate fecha) {
        MisionHuerto mision = misiones.findById(misionHuertoId).orElseThrow();
        exigirFechaEnPeriodo(mision, plantillas.findById(mision.getPlantillaId()).orElseThrow().getRecurrencia(), fecha);
    }

    private void exigirFechaEnPeriodo(MisionHuerto mision, RecurrenciaMision recurrencia, LocalDate fecha) {
        if (!recurrencia.periodica()) return;
        LocalDate fin = recurrencia.finPeriodo(mision.getPeriodo());
        if (fecha.isBefore(mision.getPeriodo()) || fecha.isAfter(fin))
            throw new ReglaNegocioException("La fecha de la actividad debe estar dentro del periodo del reto ("
                    + Fechas.dia(mision.getPeriodo()) + " al " + Fechas.dia(fin) + ").");
    }

    @Transactional(readOnly = true)
    public Optional<RecompensaMision> recompensa(Long misionHuertoId) {
        if (misionHuertoId == null) return Optional.empty();
        return misiones.findById(misionHuertoId).flatMap(m -> plantillas.findById(m.getPlantillaId())
                .map(p -> new RecompensaMision(p.getPuntosIndividuales(), p.getPuntosComunitarios(), p.getProgreso())));
    }

    @Transactional
    public void vincularActividad(Long misionHuertoId, Long huertoId, Long actividadId) {
        MisionHuerto mision = misiones.bloquearPorIdYHuerto(misionHuertoId, huertoId)
                .orElseThrow(() -> new ReglaNegocioException("La misión no pertenece a este huerto."));
        mision.iniciar(actividadId);
    }

    @Transactional
    public void reenviarActividad(Long actividadId) {
        misiones.findByActividadId(actividadId).ifPresent(MisionHuerto::reenviar);
    }

    @Transactional
    public void completarPorActividad(Long actividadId, boolean aprobada) {
        Optional<MisionHuerto> encontrada = misiones.findByActividadId(actividadId);
        if (encontrada.isEmpty()) return; // Las actividades libres conservan el comportamiento anterior.
        MisionHuerto mision = encontrada.get();
        if (!aprobada) { mision.rechazar(); return; }
        if (plantillas.findById(mision.getPlantillaId()).orElseThrow().getRecurrencia().periodica()) {
            mision.completarYEsperar();
            return;
        }
        mision.completar();
        desbloquearDependientes(mision.getHuertoId());
    }

    /** Verdadero cuando el huerto completó todas las misiones de la ruta de inicio. */
    @Transactional(readOnly = true)
    public boolean rutaCompleta(Long huertoId) {
        return dependenciasRepo.rutaCompleta(huertoId);
    }

    public record ProgresoRuta(int completadas, int total) {}

    /** Cuántas misiones de la ruta de inicio lleva el huerto. */
    @Transactional(readOnly = true)
    public ProgresoRuta progresoRuta(Long huertoId) {
        int[] r = dependenciasRepo.progresoRuta(huertoId);
        return new ProgresoRuta(r[0], r[1]);
    }

    private void desbloquearDependientes(Long huertoId) {
        List<MisionHuerto> delHuerto = misiones.findByHuertoIdOrderByIdAsc(huertoId);
        Map<Long, MisionHuerto> porPlantilla = delHuerto.stream()
                .filter(m -> m.getPeriodo().equals(RecurrenciaMision.PERIODO_UNICO))
                .collect(Collectors.toMap(MisionHuerto::getPlantillaId, m -> m));
        for (MisionHuerto candidata : delHuerto) {
            if (candidata.getEstado() != EstadoMision.BLOQUEADA) continue;
            List<Long> dependencias = dependenciasRepo.requisitos(candidata.getPlantillaId());
            if (!dependencias.isEmpty() && dependencias.stream().allMatch(id ->
                    porPlantilla.containsKey(id) && porPlantilla.get(id).getEstado() == EstadoMision.COMPLETADA)) {
                dependenciasRepo.habilitar(candidata.getId());
            }
        }
    }
}
