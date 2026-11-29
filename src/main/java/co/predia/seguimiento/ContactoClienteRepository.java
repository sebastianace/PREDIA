package co.predia.seguimiento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactoClienteRepository extends JpaRepository<ContactoCliente, Long> {

    /** Los más recientes primero; siempre acotado a la inmobiliaria. */
    List<ContactoCliente> findByInmobiliariaIdAndClienteIdOrderByCreadoEnDescIdDesc(Long inmobiliariaId, Long clienteId);
}
