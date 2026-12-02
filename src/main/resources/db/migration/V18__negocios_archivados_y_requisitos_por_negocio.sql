-- «Eliminar» un negocio cerrado o cancelado lo oculta de las listas, pero no lo borra: la venta sigue contando en el
-- rendimiento del equipo y la administradora puede recuperarlo.
ALTER TABLE negocio
    ADD COLUMN archivado_en  TIMESTAMPTZ,
    ADD COLUMN archivado_por BIGINT REFERENCES usuario (id);

-- Cada negocio decide qué documentos se piden: uno del catálogo se puede quitar (se oculta y no cuenta para «listo para
-- firmar») y volver a agregar.
ALTER TABLE requisito_negocio
    ADD COLUMN excluido BOOLEAN NOT NULL DEFAULT FALSE;

-- Un documento escrito a mano vale solo para ese negocio (negocio_id); el catálogo general sigue con negocio_id nulo.
ALTER TABLE requisito_catalogo
    ADD COLUMN negocio_id BIGINT REFERENCES negocio (id) ON DELETE CASCADE;
CREATE INDEX ix_requisito_catalogo_negocio ON requisito_catalogo (negocio_id) WHERE negocio_id IS NOT NULL;
