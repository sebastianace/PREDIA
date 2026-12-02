package co.predia.cierre.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RequisitoCatalogoRepository extends JpaRepository<RequisitoCatalogo, Long> {

    /** El catálogo general (sin los documentos escritos a mano para un negocio). */
    List<RequisitoCatalogo> findByInmobiliariaIdAndNegocioIdIsNullOrderByOrdenAscIdAsc(Long inmobiliariaId);

    /** Los documentos escritos a mano para un negocio. */
    List<RequisitoCatalogo> findByInmobiliariaIdAndNegocioIdOrderByOrdenAscIdAsc(Long inmobiliariaId, Long negocioId);

    List<RequisitoCatalogo> findByInmobiliariaIdOrderByOrdenAscIdAsc(Long inmobiliariaId);

    List<RequisitoCatalogo> findByInmobiliariaIdAndActivoTrueOrderByOrdenAscIdAsc(Long inmobiliariaId);

    Optional<RequisitoCatalogo> findByIdAndInmobiliariaId(Long id, Long inmobiliariaId);

    long countByInmobiliariaIdAndNegocioIdIsNull(Long inmobiliariaId);
}
