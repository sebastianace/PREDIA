-- Seguimiento de clientes: de dónde llegó cada uno, en qué punto va y qué se habló. La bandeja «A quién escribir hoy»
-- se calcula con estas columnas y con reglas en Java; nada de esto lo escribe la IA.
ALTER TABLE cliente
    ADD COLUMN fuente VARCHAR(12) NOT NULL DEFAULT 'OTRO'
        CHECK (fuente IN ('MARKETPLACE', 'TIKTOK', 'INSTAGRAM', 'REFERIDO', 'OTRO')),
    ADD COLUMN estado_seguimiento VARCHAR(12) NOT NULL DEFAULT 'NUEVO'
        CHECK (estado_seguimiento IN ('NUEVO', 'CONVERSANDO', 'VISITA_HECHA', 'CON_OFERTA', 'COMPRADO', 'DESCARTADO')),
    -- NULL = todavía no se le ha escrito: la cuenta de días arranca en la fecha de creación.
    ADD COLUMN ultimo_contacto_en TIMESTAMPTZ,
    -- Fecha en la que el asesor quiere volver a escribirle (también sirve para «posponer»).
    ADD COLUMN proximo_contacto DATE,
    ADD COLUMN motivo_descarte VARCHAR(200);

ALTER TABLE cliente ADD CONSTRAINT ck_cliente_descarte
    CHECK (estado_seguimiento <> 'DESCARTADO' OR motivo_descarte IS NOT NULL);

CREATE INDEX ix_cliente_seguimiento ON cliente (inmobiliaria_id, estado_seguimiento);

-- Historial de contactos. Se borra junto con el cliente (derecho de supresión, Ley 1581 de 2012).
CREATE TABLE contacto_cliente (
    id               BIGSERIAL PRIMARY KEY,
    inmobiliaria_id  BIGINT       NOT NULL REFERENCES inmobiliaria (id),
    cliente_id       BIGINT       NOT NULL REFERENCES cliente (id) ON DELETE CASCADE,
    usuario_id       BIGINT       NOT NULL REFERENCES usuario (id),
    canal            VARCHAR(10)  NOT NULL CHECK (canal IN ('WHATSAPP', 'LLAMADA', 'VISITA', 'OTRO')),
    nota             VARCHAR(1000) NOT NULL DEFAULT '',
    -- Inmuebles que se le ofrecieron en este contacto: para no repetírselos en el siguiente mensaje.
    inmuebles_ofrecidos BIGINT[]  NOT NULL DEFAULT '{}',
    creado_en        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_contacto_cliente ON contacto_cliente (cliente_id, creado_en DESC);

-- A partir de cuántos días sin contacto un cliente aparece en la bandeja (la inmobiliaria lo ajusta).
ALTER TABLE parametros_inmobiliaria
    ADD COLUMN dias_sin_contacto SMALLINT NOT NULL DEFAULT 3 CHECK (dias_sin_contacto BETWEEN 1 AND 30);
