package co.predia.clientes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente comprador. Solo se guarda con la autorización de tratamiento de datos registrada (Ley 1581 de 2012):
 * la fecha y el asesor que la registró quedan en el propio registro, y la base de datos exige el consentimiento.
 */
@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inmobiliaria_id", nullable = false, updatable = false)
    private Long inmobiliariaId;

    @Column(nullable = false)
    private String nombre;

    private String email;

    private String telefono;

    @Column(name = "ingreso_familiar", nullable = false)
    private BigDecimal ingresoFamiliar;

    @Column(nullable = false)
    private BigDecimal ahorro = BigDecimal.ZERO;

    @Column(name = "deudas_mensuales", nullable = false)
    private BigDecimal deudasMensuales = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Intencion intencion;

    @Column(name = "habitaciones_min", nullable = false)
    private short habitacionesMin;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> zonas = new ArrayList<>();

    @Column(nullable = false)
    private String preferencias = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FuenteCliente fuente = FuenteCliente.OTRO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_seguimiento", nullable = false)
    private EstadoSeguimiento estadoSeguimiento = EstadoSeguimiento.NUEVO;

    /** Null mientras no se le haya escrito: la cuenta de días arranca en la fecha de creación. */
    @Column(name = "ultimo_contacto_en")
    private Instant ultimoContactoEn;

    @Column(name = "proximo_contacto")
    private LocalDate proximoContacto;

    @Column(name = "motivo_descarte")
    private String motivoDescarte;

    /** El asesor responsable. Nace del que registró al cliente; null = sin asesor. Lo cambia el administrador. */
    @Column(name = "asesor_id")
    private Long asesorId;

    @Column(name = "autorizacion_datos", nullable = false, updatable = false)
    private boolean autorizacionDatos;

    @Column(name = "autorizacion_fecha", nullable = false, updatable = false)
    private Instant autorizacionFecha;

    @Column(name = "autorizacion_registrada_por", nullable = false, updatable = false)
    private Long autorizacionRegistradaPor;

    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn = Instant.now();

    protected Cliente() {
    }

    public Cliente(Long inmobiliariaId, Long registradaPor) {
        this.inmobiliariaId = inmobiliariaId;
        this.autorizacionDatos = true;
        this.autorizacionFecha = Instant.now();
        this.autorizacionRegistradaPor = registradaPor;
        this.asesorId = registradaPor;
    }

    public void asignarAsesor(Long asesorId) {
        this.asesorId = asesorId;
    }

    @PreUpdate
    void alActualizar() {
        this.actualizadoEn = Instant.now();
    }

    public void actualizarPerfil(String nombre, String email, String telefono, BigDecimal ingresoFamiliar,
                                 BigDecimal ahorro, BigDecimal deudasMensuales, Intencion intencion,
                                 short habitacionesMin, List<String> zonas, String preferencias) {
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.ingresoFamiliar = ingresoFamiliar;
        this.ahorro = ahorro;
        this.deudasMensuales = deudasMensuales;
        this.intencion = intencion;
        this.habitacionesMin = habitacionesMin;
        this.zonas = new ArrayList<>(zonas);
        this.preferencias = preferencias == null ? "" : preferencias;
    }

    public void cambiarFuente(FuenteCliente fuente) {
        this.fuente = fuente == null ? FuenteCliente.OTRO : fuente;
    }

    /** Registra que se le escribió o habló al cliente: avanza la fecha de último contacto y fija el próximo. */
    public void registrarContacto(Instant cuando, LocalDate proximo) {
        this.ultimoContactoEn = cuando;
        this.proximoContacto = proximo;
        if (estadoSeguimiento == EstadoSeguimiento.NUEVO) {
            this.estadoSeguimiento = EstadoSeguimiento.CONVERSANDO;
        }
    }

    public void cambiarEstado(EstadoSeguimiento estado, String motivoDescarte) {
        this.estadoSeguimiento = estado;
        this.motivoDescarte = estado == EstadoSeguimiento.DESCARTADO ? motivoDescarte : null;
        if (estado.estaCerrado()) {
            this.proximoContacto = null;
        }
    }

    public void programarProximoContacto(LocalDate fecha) {
        this.proximoContacto = fecha;
    }

    public Long getId() { return id; }
    public Long getInmobiliariaId() { return inmobiliariaId; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getTelefono() { return telefono; }
    public BigDecimal getIngresoFamiliar() { return ingresoFamiliar; }
    public BigDecimal getAhorro() { return ahorro; }
    public BigDecimal getDeudasMensuales() { return deudasMensuales; }
    public Intencion getIntencion() { return intencion; }
    public short getHabitacionesMin() { return habitacionesMin; }
    public List<String> getZonas() { return zonas; }
    public String getPreferencias() { return preferencias; }
    public boolean isAutorizacionDatos() { return autorizacionDatos; }
    /** El asesor del cliente: quien registró su autorización de datos. */
    public Long getAutorizacionRegistradaPor() { return autorizacionRegistradaPor; }
    public Instant getAutorizacionFecha() { return autorizacionFecha; }
    public Instant getCreadoEn() { return creadoEn; }
    public Long getAsesorId() { return asesorId; }
    public FuenteCliente getFuente() { return fuente; }
    public EstadoSeguimiento getEstadoSeguimiento() { return estadoSeguimiento; }
    public Instant getUltimoContactoEn() { return ultimoContactoEn; }
    public LocalDate getProximoContacto() { return proximoContacto; }
    public String getMotivoDescarte() { return motivoDescarte; }
}
