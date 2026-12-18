package ec.edu.epn.huertos.gamificacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.edu.epn.huertos.actividades.aplicacion.ActividadServicio;
import ec.edu.epn.huertos.actividades.aplicacion.FormularioActividad;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.comunidades.aplicacion.SolicitudComunidadServicio;
import ec.edu.epn.huertos.comunidades.dominio.Integrante;
import ec.edu.epn.huertos.comunidades.persistencia.SolicitudComunidadRepository;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.evidencias.aplicacion.RevisionServicio;
import ec.edu.epn.huertos.evidencias.dominio.EstadoRevision;
import ec.edu.epn.huertos.evidencias.persistencia.EnvioEvidenciaRepository;
import ec.edu.epn.huertos.misiones.aplicacion.MisionServicio;
import ec.edu.epn.huertos.misiones.aplicacion.MisionServicio.MisionVista;
import ec.edu.epn.huertos.misiones.dominio.EstadoMision;
import ec.edu.epn.huertos.soporte.concurrencia.EjecucionConcurrente;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos.Escenario;
import ec.edu.epn.huertos.soporte.datos.ImagenesPrueba;
import ec.edu.epn.huertos.soporte.integracion.PruebaIntegracion;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/** Retos periódicos, racha de riego e insignias contra PostgreSQL real (HU-052, HU-053, HU-054). */
class RetosRachaInsigniasIT extends PruebaIntegracion {

    @Autowired FabricaDatos fabrica;
    @Autowired MisionServicio misiones;
    @Autowired ActividadServicio actividades;
    @Autowired RevisionServicio revision;
    @Autowired EnvioEvidenciaRepository envios;
    @Autowired RachaServicio rachas;
    @Autowired InsigniaServicio insignias;
    @Autowired GamificacionServicio gamificacion;
    @Autowired SolicitudComunidadServicio solicitudes;
    @Autowired SolicitudComunidadRepository solicitudesRepo;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transacciones;

    private Long registrar(Escenario e, TipoActividad tipo, LocalDate fecha, List<Integrante> quienes, Long misionId) {
        FormularioActividad form = new FormularioActividad();
        form.setTipo(tipo);
        form.setDescripcion("Actividad de prueba");
        form.setFecha(fecha);
        form.setParticipanteIds(quienes.stream().map(Integrante::getId).toList());
        return actividades.registrar(e.gestorUsuario().getId(), form, ImagenesPrueba.foto(), misionId);
    }

    private void aprobar(Escenario e, Long actividadId) {
        Long envio = envios.findByActividadIdOrderByNumeroAsc(actividadId).getLast().getId();
        revision.decidir(e.revisor().getId(), envio, EstadoRevision.APROBADA, null);
    }

    private void rechazar(Escenario e, Long actividadId) {
        Long envio = envios.findByActividadIdOrderByNumeroAsc(actividadId).getLast().getId();
        revision.decidir(e.revisor().getId(), envio, EstadoRevision.RECHAZADA, "Foto borrosa");
    }

    private MisionVista reto(Escenario e, String codigo, LocalDate hoy) {
        return misiones.listarParaHuerto(e.huerto().getId(), hoy).stream()
                .filter(m -> m.codigo().equals(codigo))
                .findFirst()
                .orElseThrow();
    }

    private long contar(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    @Test
    void elRetoDiarioSeCompletaUnaVezSeAbreAlDiaSiguienteYConservaElAnterior() {
        Escenario e = fabrica.escenario(1);
        misiones.crearParaHuerto(e.huerto().getId());
        LocalDate hoy = Fechas.hoy();

        MisionVista disponible = reto(e, "RETO_RIEGO_DIA", hoy);
        assertThat(disponible.estado()).isEqualTo(EstadoMision.DISPONIBLE);

        Long actividad = registrar(e, TipoActividad.RIEGO, hoy, List.of(e.gestor()), disponible.id());
        assertThat(reto(e, "RETO_RIEGO_DIA", hoy).estado()).isEqualTo(EstadoMision.EN_REVISION);
        aprobar(e, actividad);

        MisionVista hecho = reto(e, "RETO_RIEGO_DIA", hoy);
        assertThat(hecho.estado()).isEqualTo(EstadoMision.ENFRIAMIENTO);
        assertThat(hecho.vuelveEl()).isEqualTo(Fechas.dia(hoy.plusDays(1)));
        assertThat(contar("select coalesce(sum(puntos),0) from recompensa_individual where actividad_id = ?", actividad))
                .isEqualTo(5);

        // No se puede volver a hacer el mismo reto el mismo día.
        assertThatThrownBy(() -> registrar(e, TipoActividad.RIEGO, hoy, List.of(e.gestor()), disponible.id()))
                .isInstanceOf(ReglaNegocioException.class);

        // Mañana el reto está disponible otra vez y el de hoy queda guardado.
        MisionVista manana = reto(e, "RETO_RIEGO_DIA", hoy.plusDays(1));
        assertThat(manana.estado()).isEqualTo(EstadoMision.DISPONIBLE);
        assertThat(manana.id()).isNotEqualTo(disponible.id());
        assertThat(contar("select count(*) from mision_huerto m join mision_plantilla p on p.id = m.plantilla_id"
                        + " where m.huerto_id = ? and p.codigo = 'RETO_RIEGO_DIA'", e.huerto().getId()))
                .isEqualTo(2);
    }

    @Test
    void unaEvidenciaRechazadaSeCorrigeYSeReenviaSinPerderElReto() {
        Escenario e = fabrica.escenario(1);
        misiones.crearParaHuerto(e.huerto().getId());
        LocalDate hoy = Fechas.hoy();
        MisionVista reto = reto(e, "RETO_RIEGO_DIA", hoy);
        Long actividad = registrar(e, TipoActividad.RIEGO, hoy, List.of(e.gestor()), reto.id());

        rechazar(e, actividad);
        MisionVista rechazado = reto(e, "RETO_RIEGO_DIA", hoy);
        assertThat(rechazado.estado()).isEqualTo(EstadoMision.DISPONIBLE);
        assertThat(rechazado.actividadId()).isEqualTo(actividad);
        assertThat(contar("select count(*) from recompensa_individual where actividad_id = ?", actividad)).isZero();

        FormularioActividad form = new FormularioActividad();
        form.setTipo(TipoActividad.RIEGO);
        form.setDescripcion("Foto nueva");
        form.setFecha(hoy);
        form.setParticipanteIds(List.of(e.gestor().getId()));
        actividades.reenviar(e.gestorUsuario().getId(), actividad, form, "Ahora sí se ve", ImagenesPrueba.foto());
        assertThat(reto(e, "RETO_RIEGO_DIA", hoy).estado()).isEqualTo(EstadoMision.EN_REVISION);
        aprobar(e, actividad);
        assertThat(reto(e, "RETO_RIEGO_DIA", hoy).estado()).isEqualTo(EstadoMision.ENFRIAMIENTO);
    }

    @Test
    void unaAprobacionTardiaCuentaParaElPeriodoDeLaActividad() {
        Escenario e = fabrica.escenario(1);
        misiones.crearParaHuerto(e.huerto().getId());
        LocalDate hoy = Fechas.hoy();
        MisionVista reto = reto(e, "RETO_RIEGO_DIA", hoy);
        Long actividad = registrar(e, TipoActividad.RIEGO, hoy, List.of(e.gestor()), reto.id());

        // El día pasa sin revisión: el reto de ayer sigue en revisión y se ve al abrir el de hoy.
        List<MisionVista> alDiaSiguiente = misiones.listarParaHuerto(e.huerto().getId(), hoy.plusDays(1));
        assertThat(alDiaSiguiente.stream().filter(m -> m.codigo().equals("RETO_RIEGO_DIA")).map(MisionVista::estado))
                .containsExactlyInAnyOrder(EstadoMision.EN_REVISION, EstadoMision.DISPONIBLE);

        aprobar(e, actividad);
        // Se aprueba el reto de su propio día; el del día siguiente sigue libre.
        assertThat(contar("select count(*) from mision_huerto m join mision_plantilla p on p.id = m.plantilla_id"
                        + " where m.huerto_id = ? and p.codigo = 'RETO_RIEGO_DIA' and m.estado = 'ENFRIAMIENTO'",
                        e.huerto().getId()))
                .isEqualTo(1);
        assertThat(reto(e, "RETO_RIEGO_DIA", hoy.plusDays(1)).estado()).isEqualTo(EstadoMision.DISPONIBLE);
    }

    @Test
    void laActividadDebeCaerDentroDelPeriodoDelReto() {
        Escenario e = fabrica.escenario(1);
        misiones.crearParaHuerto(e.huerto().getId());
        MisionVista reto = reto(e, "RETO_RIEGO_DIA", Fechas.hoy());
        assertThatThrownBy(() -> registrar(e, TipoActividad.RIEGO, Fechas.hoy().minusDays(3), List.of(e.gestor()), reto.id()))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void sieteRiegosSeguidosDanElBonoUnaSolaVez() {
        Escenario e = fabrica.escenario(1);
        Long comunidad = e.comunidad().getId();
        LocalDate hoy = Fechas.hoy();
        long antes = gamificacion.puntosComunitarios(comunidad);

        for (int i = 6; i >= 0; i--) {
            aprobar(e, registrar(e, TipoActividad.RIEGO, hoy.minusDays(i), List.of(e.gestor()), null));
            if (i > 0) {
                assertThat(contar("select count(*) from recompensa_comunitaria where comunidad_id = ? and"
                                + " motivo = 'BONO_RACHA'", comunidad)).isZero();
            }
        }
        assertThat(rachas.de(comunidad).actual()).isEqualTo(7);
        assertThat(contar("select count(*) from recompensa_comunitaria where comunidad_id = ? and motivo = 'BONO_RACHA'",
                        comunidad)).isEqualTo(1);
        long porActividades = contar("select coalesce(sum(puntos),0) from recompensa_comunitaria where comunidad_id = ?"
                + " and motivo = 'ACTIVIDAD'", comunidad);
        assertThat(gamificacion.puntosComunitarios(comunidad) - antes).isEqualTo(porActividades + 15);

        // Un riego más, ya sin racha nueva que premiar: el bono no se repite.
        aprobar(e, registrar(e, TipoActividad.RIEGO, hoy.minusDays(7), List.of(e.gestor()), null));
        assertThat(contar("select count(*) from recompensa_comunitaria where comunidad_id = ? and motivo = 'BONO_RACHA'",
                        comunidad)).isEqualTo(1);
        assertThat(contar("select count(*) from insignia_otorgada where comunidad_id = ? and codigo = 'SEMANA_CONSTANTE'",
                        comunidad)).isEqualTo(1);
    }

    @Test
    void dosAprobacionesConcurrentesRegistranUnSoloBonoYUnaSolaInsignia() throws Exception {
        Escenario e = fabrica.escenario(1);
        Long comunidad = e.comunidad().getId();
        LocalDate hoy = Fechas.hoy();
        List<Integrante> integrantes = List.of(e.gestor());
        for (int dias = 6; dias >= 2; dias--) {
            aprobar(e, registrar(e, TipoActividad.RIEGO, hoy.minusDays(dias), integrantes, null));
        }
        Long ayer = registrar(e, TipoActividad.RIEGO, hoy.minusDays(1), integrantes, null);
        Long hoyId = registrar(e, TipoActividad.RIEGO, hoy, integrantes, null);
        var primeraAprobada = new CompletableFuture<Void>();
        var segundoPid = new CompletableFuture<Integer>();
        var segundaAprobada = new CompletableFuture<Void>();

        assertThat(EjecucionConcurrente.exitos(List.of(
                () -> {
                    TransactionStatus primera = transacciones.getTransactionManager()
                            .getTransaction(transacciones);
                    try {
                        aprobar(e, ayer);
                        primeraAprobada.complete(null);
                        esperarSegundaAprobacion(segundoPid.get(8, TimeUnit.SECONDS), segundaAprobada);
                    } catch (Exception | AssertionError error) {
                        transacciones.getTransactionManager().rollback(primera);
                        throw error;
                    }
                    transacciones.getTransactionManager().commit(primera);
                    return true;
                },
                () -> {
                    primeraAprobada.get(8, TimeUnit.SECONDS);
                    transacciones.executeWithoutResult(estado -> {
                        segundoPid.complete(jdbc.queryForObject("select pg_backend_pid()", Integer.class));
                        aprobar(e, hoyId);
                        segundaAprobada.complete(null);
                    });
                    return true;
                }))).isEqualTo(2);

        assertThat(rachas.de(comunidad).actual()).isEqualTo(7);
        assertThat(contar("select count(*) from recompensa_comunitaria where comunidad_id = ? and motivo = 'BONO_RACHA'",
                comunidad)).isEqualTo(1);
        assertThat(contar("select puntos from recompensa_comunitaria where comunidad_id = ? and motivo = 'BONO_RACHA'",
                comunidad)).isEqualTo(15);
        assertThat(contar("select count(*) from insignia_otorgada where comunidad_id = ? and codigo = 'SEMANA_CONSTANTE'",
                comunidad)).isEqualTo(1);
    }

    private void esperarSegundaAprobacion(int segundoPid, CompletableFuture<Void> segundaAprobada)
            throws InterruptedException {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < limite) {
            // Con el arreglo, la segunda transacción espera el bloqueo. Sin él, aprueba antes del primer commit.
            if (segundaAprobada.isDone() || Boolean.TRUE.equals(jdbc.queryForObject(
                    "select pg_backend_pid() = any(pg_blocking_pids(?))", Boolean.class, segundoPid))) {
                return;
            }
            TimeUnit.MILLISECONDS.sleep(20);
        }
        throw new AssertionError("La segunda aprobación no terminó ni esperó el bloqueo de la primera");
    }

    @Test
    void unDiaSinRiegoAprobadoNoDaElBono() {
        Escenario e = fabrica.escenario(1);
        LocalDate hoy = Fechas.hoy();
        for (int i : new int[] {6, 5, 4, 2, 1, 0}) { // falta el día 3
            aprobar(e, registrar(e, TipoActividad.RIEGO, hoy.minusDays(i), List.of(e.gestor()), null));
        }
        assertThat(rachas.de(e.comunidad().getId()).actual()).isEqualTo(3);
        assertThat(contar("select count(*) from recompensa_comunitaria where comunidad_id = ? and motivo = 'BONO_RACHA'",
                        e.comunidad().getId())).isZero();
    }

    @Test
    void laBaseDeDatosNoAdmiteUnSegundoBonoNiRetirarlo() {
        Escenario e = fabrica.escenario(1);
        Long comunidad = e.comunidad().getId();
        String insertar = "insert into recompensa_comunitaria (comunidad_id, puntos, progreso, motivo) values (?, 15, 0,"
                + " 'BONO_RACHA')";
        jdbc.update(insertar, comunidad);
        assertThatThrownBy(() -> jdbc.update(insertar, comunidad)).isInstanceOf(Exception.class);
        assertThatThrownBy(() -> jdbc.update("delete from recompensa_comunitaria where comunidad_id = ?", comunidad))
                .isInstanceOf(Exception.class);
    }

    @Test
    void lasInsigniasIndividualesSeOtorganUnaVezYSoloAQuienParticipo() {
        Escenario e = fabrica.escenario(2);
        Integrante participante = e.participantes().get(0);
        Integrante otro = e.participantes().get(1);
        LocalDate hoy = Fechas.hoy();

        aprobar(e, registrar(e, TipoActividad.SIEMBRA, hoy, List.of(participante), null));
        aprobar(e, registrar(e, TipoActividad.SIEMBRA, hoy, List.of(participante), null));
        aprobar(e, registrar(e, TipoActividad.COSECHA, hoy, List.of(participante), null));

        assertThat(insignias.individuales(participante.getId()))
                .filteredOn(InsigniaVista::obtenida)
                .extracting(InsigniaVista::codigo)
                .containsExactlyInAnyOrder("PRIMERA_SIEMBRA", "PRIMERA_COSECHA");
        assertThat(contar("select count(*) from insignia_otorgada where integrante_id = ? and codigo = 'PRIMERA_SIEMBRA'",
                        participante.getId())).isEqualTo(1);
        assertThat(insignias.individuales(otro.getId())).noneMatch(InsigniaVista::obtenida);
    }

    @Test
    void diezActividadesAprobadasDanSuInsigniaYUnaRechazadaNoCuenta() {
        Escenario e = fabrica.escenario(1);
        Integrante yo = e.participantes().get(0);
        LocalDate hoy = Fechas.hoy();
        rechazar(e, registrar(e, TipoActividad.RIEGO, hoy, List.of(yo), null));
        for (int i = 0; i < 9; i++) {
            aprobar(e, registrar(e, TipoActividad.RIEGO, hoy, List.of(yo), null));
        }
        assertThat(insignias.individuales(yo.getId()))
                .filteredOn(v -> v.codigo().equals("DIEZ_ACTIVIDADES"))
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.obtenida()).isFalse();
                    assertThat(v.avance()).isEqualTo("9 de 10 actividades aprobadas");
                });
        aprobar(e, registrar(e, TipoActividad.RIEGO, hoy, List.of(yo), null));
        assertThat(insignias.individuales(yo.getId()))
                .filteredOn(v -> v.codigo().equals("DIEZ_ACTIVIDADES"))
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.obtenida()).isTrue();
                    assertThat(v.nueva()).isTrue();
                });
        insignias.marcarVistasDeIntegrante(yo.getId());
        assertThat(insignias.individuales(yo.getId())).noneMatch(InsigniaVista::nueva);
    }

    @Test
    void laRutaCompletaSoloSeOtorgaConLasNueveMisionesYNoSeRepite() {
        Escenario e = fabrica.escenario(1);
        Long huerto = e.huerto().getId();
        misiones.crearParaHuerto(huerto);
        assertThat(misiones.rutaCompleta(huerto)).isFalse();
        jdbc.update("update mision_huerto m set estado = 'COMPLETADA' from mision_plantilla p where p.id = m.plantilla_id"
                + " and m.huerto_id = ? and p.recurrencia = 'UNICA'", huerto);
        assertThat(misiones.rutaCompleta(huerto)).isTrue();

        aprobar(e, registrar(e, TipoActividad.RIEGO, Fechas.hoy(), List.of(e.gestor()), null));
        aprobar(e, registrar(e, TipoActividad.RIEGO, Fechas.hoy(), List.of(e.gestor()), null));
        assertThat(contar("select count(*) from insignia_otorgada where comunidad_id = ? and codigo = 'RUTA_COMPLETA'",
                        e.comunidad().getId())).isEqualTo(1);
    }

    @Test
    void unaInsigniaOtorgadaNoSePuedeBorrar() {
        Escenario e = fabrica.escenario(1);
        aprobar(e, registrar(e, TipoActividad.SIEMBRA, Fechas.hoy(), List.of(e.gestor()), null));
        assertThatThrownBy(() -> jdbc.update("delete from insignia_otorgada where comunidad_id = ?", e.comunidad().getId()))
                .isInstanceOf(Exception.class);
    }

    @Test
    void eliminarUnaComunidadConRetosEInsigniasLaBorraPorCompleto() {
        Escenario e = fabrica.escenario(1);
        Long comunidad = e.comunidad().getId();
        misiones.crearParaHuerto(e.huerto().getId());
        MisionVista reto = reto(e, "RETO_RIEGO_DIA", Fechas.hoy());
        aprobar(e, registrar(e, TipoActividad.SIEMBRA, Fechas.hoy(), List.of(e.gestor()), null));
        aprobar(e, registrar(e, TipoActividad.RIEGO, Fechas.hoy(), List.of(e.gestor()), reto.id()));
        assertThat(contar("select count(*) from insignia_otorgada where comunidad_id = ?", comunidad)).isPositive();

        solicitudes.solicitarEliminacion(e.gestorUsuario().getId(), comunidad, "La comunidad dejó de funcionar.");
        solicitudes.aprobar(e.revisor().getId(),
                solicitudesRepo.findBySolicitanteIdOrderByCreadaEnDesc(e.gestorUsuario().getId()).getFirst().getId());

        assertThat(contar("select count(*) from insignia_otorgada where comunidad_id = ?", comunidad)).isZero();
        assertThat(contar("select count(*) from mision_huerto where huerto_id = ?", e.huerto().getId())).isZero();
        assertThat(contar("select count(*) from huerto where id = ?", e.huerto().getId())).isZero();
    }
}
