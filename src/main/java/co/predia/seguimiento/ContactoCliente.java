package co.predia.seguimiento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Una vez que el asesor habló o escribió con el cliente. El historial se borra junto con el cliente. */
@Entity
@Table(name = "contacto_cliente")
public class ContactoCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inmobiliaria_id", nullable = false, updatable = false)
    private Long inmobiliariaId;

    @Column(name = "cliente_id", nullable = false, updatable = false)
    private Long clienteId;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private CanalContacto canal;

    @Column(nullable = false, updatable = false)
    private String nota = "";

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "inmuebles_ofrecidos", nullable = false, updatable = false, columnDefinition = "bigint[]")
    private List<Long> inmueblesOfrecidos = new ArrayList<>();

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected ContactoCliente() {
    }

    public ContactoCliente(Long inmobiliariaId, Long clienteId, Long usuarioId, CanalContacto canal, String nota,
                           List<Long> inmueblesOfrecidos, Instant creadoEn) {
        this.inmobiliariaId = inmobiliariaId;
        this.clienteId = clienteId;
        this.usuarioId = usuarioId;
        this.canal = canal;
        this.nota = nota == null ? "" : nota.strip();
        this.inmueblesOfrecidos = new ArrayList<>(inmueblesOfrecidos);
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public Long getInmobiliariaId() { return inmobiliariaId; }
    public Long getClienteId() { return clienteId; }
    public Long getUsuarioId() { return usuarioId; }
    public CanalContacto getCanal() { return canal; }
    public String getNota() { return nota; }
    public List<Long> getInmueblesOfrecidos() { return inmueblesOfrecidos; }
    public Instant getCreadoEn() { return creadoEn; }
}
