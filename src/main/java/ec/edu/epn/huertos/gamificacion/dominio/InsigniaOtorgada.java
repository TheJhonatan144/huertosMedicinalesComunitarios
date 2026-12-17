package ec.edu.epn.huertos.gamificacion.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Insignia ya obtenida. Con integrante es individual; sin él, de toda la comunidad. La base de datos garantiza
 * que se otorga una sola vez y que no se retira (RN-GAM-05).
 */
@Entity
@Table(name = "insignia_otorgada")
public class InsigniaOtorgada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private Insignia codigo;

    @Column(name = "comunidad_id", nullable = false, updatable = false)
    private Long comunidadId;

    @Column(name = "integrante_id", updatable = false)
    private Long integranteId;

    @Column(name = "otorgada_en", nullable = false, updatable = false)
    private Instant otorgadaEn = Instant.now();

    /** Falso hasta que la persona ve el aviso de que la ganó. */
    @Column(nullable = false)
    private boolean vista;

    protected InsigniaOtorgada() {
    }

    public Insignia getCodigo() { return codigo; }
    public Instant getOtorgadaEn() { return otorgadaEn; }
    public boolean isVista() { return vista; }
}
