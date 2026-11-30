-- Ícono de cada inmobiliaria: la pestaña del navegador y el ícono en la pantalla de inicio del celular. Va aparte, como el
-- logo, para que leer la marca nunca cargue bytes. Se guardan dos tamaños ya calculados (192 y 512 píxeles).
CREATE TABLE icono_marca (
    inmobiliaria_id BIGINT      PRIMARY KEY REFERENCES inmobiliaria (id) ON DELETE CASCADE,
    png192          BYTEA       NOT NULL,
    png512          BYTEA       NOT NULL,
    version         VARCHAR(64) NOT NULL,
    actualizado_en  TIMESTAMPTZ NOT NULL DEFAULT now()
);
