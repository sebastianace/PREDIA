package co.predia.inventario.publicacion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/** Un anuncio de un inmueble en un canal. Mientras {@code retiradoEn} sea null, el anuncio sigue publicado. */
@Entity
@Table(name = "publicacion_inmueble")
public class PublicacionInmueble {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inmobiliaria_id", nullable = false, updatable = false)
    private Long inmobiliariaId;

    @Column(name = "inmueble_id", nullable = false, updatable = false)
    private Long inmuebleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private CanalPublicacion canal;

    private String enlace;

    @Column(name = "precio_publicado", nullable = false)
    private BigDecimal precioPublicado;

    @Column(name = "publicado_en", nullable = false, updatable = false)
    private Instant publicadoEn;

    @Column(name = "retirado_en")
    private Instant retiradoEn;

    protected PublicacionInmueble() {
    }

    public PublicacionInmueble(Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal, String enlace,
                               BigDecimal precioPublicado, Instant publicadoEn) {
        this.inmobiliariaId = inmobiliariaId;
        this.inmuebleId = inmuebleId;
        this.canal = canal;
        this.enlace = enlace;
        this.precioPublicado = precioPublicado;
        this.publicadoEn = publicadoEn;
    }

    public void actualizar(String enlace, BigDecimal precioPublicado) {
        this.enlace = enlace;
        this.precioPublicado = precioPublicado;
    }

    public void ponerPrecioAlDia(BigDecimal precioActual) {
        this.precioPublicado = precioActual;
    }

    public void retirar(Instant cuando) {
        this.retiradoEn = cuando;
    }

    public Long getId() { return id; }
    public Long getInmobiliariaId() { return inmobiliariaId; }
    public Long getInmuebleId() { return inmuebleId; }
    public CanalPublicacion getCanal() { return canal; }
    public String getEnlace() { return enlace; }
    public BigDecimal getPrecioPublicado() { return precioPublicado; }
    public Instant getPublicadoEn() { return publicadoEn; }
    public Instant getRetiradoEn() { return retiradoEn; }
}
