-- El asesor responsable de cada cliente. Nace del asesor que lo registró y el administrador puede cambiarlo. NULL = sin
-- asesor (por ejemplo, porque el asesor se desactivó): solo el administrador lo ve cuando la inmobiliaria trabaja
-- con «cada asesor ve sus clientes».
ALTER TABLE cliente ADD COLUMN asesor_id BIGINT REFERENCES usuario (id) ON DELETE SET NULL;
UPDATE cliente SET asesor_id = autorizacion_registrada_por;
CREATE INDEX ix_cliente_asesor ON cliente (inmobiliaria_id, asesor_id);

-- Ajustes de la inmobiliaria. Por defecto todo sigue como antes: todos ven todos los clientes.
ALTER TABLE parametros_inmobiliaria
    ADD COLUMN clientes_por_asesor BOOLEAN  NOT NULL DEFAULT FALSE,
    ADD COLUMN dias_con_oferta     SMALLINT NOT NULL DEFAULT 2 CHECK (dias_con_oferta BETWEEN 1 AND 30);
