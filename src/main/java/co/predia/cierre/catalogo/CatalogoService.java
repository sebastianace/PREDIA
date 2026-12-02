package co.predia.cierre.catalogo;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Garantiza que cada inmobiliaria tenga su catálogo: si no lo tiene, se siembra con la lista base. */
@Service
public class CatalogoService {

    private final RequisitoCatalogoRepository catalogo;

    public CatalogoService(RequisitoCatalogoRepository catalogo) {
        this.catalogo = catalogo;
    }

    /** El catálogo general de la inmobiliaria (lo que se pide por defecto a los negocios nuevos). */
    @Transactional
    public List<RequisitoCatalogo> asegurar(Long inmobiliariaId) {
        if (catalogo.countByInmobiliariaIdAndNegocioIdIsNull(inmobiliariaId) == 0) {
            catalogo.saveAll(CatalogoBase.para(inmobiliariaId));
        }
        return catalogo.findByInmobiliariaIdAndNegocioIdIsNullOrderByOrdenAscIdAsc(inmobiliariaId);
    }

    /** Lo que se le puede pedir a un negocio: el catálogo general más lo que se escribió a mano solo para él. */
    @Transactional
    public List<RequisitoCatalogo> delNegocio(Long inmobiliariaId, Long negocioId) {
        List<RequisitoCatalogo> lista = new java.util.ArrayList<>(asegurar(inmobiliariaId));
        lista.addAll(catalogo.findByInmobiliariaIdAndNegocioIdOrderByOrdenAscIdAsc(inmobiliariaId, negocioId));
        return lista;
    }
}
