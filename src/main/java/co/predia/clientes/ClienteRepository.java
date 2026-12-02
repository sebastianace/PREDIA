package co.predia.clientes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findByInmobiliariaIdOrderByNombreAsc(Long inmobiliariaId);

    Optional<Cliente> findByIdAndInmobiliariaId(Long id, Long inmobiliariaId);

    long countByInmobiliariaId(Long inmobiliariaId);

    /** Los clientes de un asesor (lo que ve un asesor cuando la inmobiliaria trabaja con «cada asesor, los suyos»). */
    List<Cliente> findByInmobiliariaIdAndAsesorIdOrderByNombreAsc(Long inmobiliariaId, Long asesorId);

    /** Deja sin asesor a los clientes de alguien que ya no trabaja en la inmobiliaria. Devuelve cuántos eran. */
    @Modifying
    @Query("update Cliente c set c.asesorId = null where c.inmobiliariaId = :inmobiliariaId and c.asesorId = :asesorId")
    int liberarDeAsesor(@Param("inmobiliariaId") Long inmobiliariaId, @Param("asesorId") Long asesorId);
}
