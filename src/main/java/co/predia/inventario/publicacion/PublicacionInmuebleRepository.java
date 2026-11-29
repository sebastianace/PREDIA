package co.predia.inventario.publicacion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Todas las consultas reciben la inmobiliaria: un id de otra inmobiliaria responde «no existe». */
public interface PublicacionInmuebleRepository extends JpaRepository<PublicacionInmueble, Long> {

    /** Los anuncios que siguen publicados, de toda la inmobiliaria. */
    List<PublicacionInmueble> findByInmobiliariaIdAndRetiradoEnIsNull(Long inmobiliariaId);

    List<PublicacionInmueble> findByInmobiliariaIdAndInmuebleIdAndRetiradoEnIsNullOrderByCanalAsc(Long inmobiliariaId,
                                                                                                  Long inmuebleId);

    Optional<PublicacionInmueble> findByInmobiliariaIdAndInmuebleIdAndCanalAndRetiradoEnIsNull(
            Long inmobiliariaId, Long inmuebleId, CanalPublicacion canal);
}
