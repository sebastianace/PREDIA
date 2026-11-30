-- Marca de cada inmobiliaria: nombre, colores, letra, datos de contacto y logo. Es una configuración por inmobiliaria
-- sobre la misma aplicación: no hay una copia del programa por cliente.
CREATE TABLE marca_inmobiliaria (
    inmobiliaria_id  BIGINT       PRIMARY KEY REFERENCES inmobiliaria (id) ON DELETE CASCADE,
    nombre_comercial VARCHAR(100) NOT NULL,
    subtitulo        VARCHAR(100),
    -- Un solo color: el resto de la paleta se calcula en Java y se revisa su contraste.
    color_principal  CHAR(7)      NOT NULL CHECK (color_principal ~ '^#[0-9a-f]{6}$'),
    tipo_letra       VARCHAR(12)  NOT NULL DEFAULT 'MODERNA' CHECK (tipo_letra IN ('MODERNA', 'CLASICA', 'REDONDEADA')),
    whatsapp         VARCHAR(30),
    instagram        VARCHAR(100),
    tiktok           VARCHAR(100),
    facebook         VARCHAR(150),
    correo           VARCHAR(150),
    sitio_web        VARCHAR(200),
    -- Hasta 4 líneas, una por renglón: lo que ofrece la inmobiliaria (sale al pie de la hoja impresa).
    servicios        TEXT         NOT NULL DEFAULT '',
    -- Dirección propia (p. ej. helen.predia.co): con ella el ingreso muestra la marca antes de iniciar sesión.
    dominio          VARCHAR(100),
    actualizado_en   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_marca_dominio ON marca_inmobiliaria (lower(dominio)) WHERE dominio IS NOT NULL;

-- El logo va aparte para que leer la marca (por ejemplo, para firmar un correo) nunca cargue bytes.
CREATE TABLE logo_marca (
    inmobiliaria_id BIGINT      PRIMARY KEY REFERENCES inmobiliaria (id) ON DELETE CASCADE,
    imagen          BYTEA       NOT NULL,
    transparente    BOOLEAN     NOT NULL,
    ancho           INTEGER     NOT NULL,
    alto            INTEGER     NOT NULL,
    version         VARCHAR(64) NOT NULL,
    actualizado_en  TIMESTAMPTZ NOT NULL DEFAULT now()
);
