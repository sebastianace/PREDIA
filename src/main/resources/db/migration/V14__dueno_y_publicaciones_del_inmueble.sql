-- El dueño del inmueble (opcional: los inmuebles ya cargados siguen funcionando) y los canales donde está anunciado.
-- Si el propietario se elimina, el inmueble no se borra: solo queda sin dueño.
ALTER TABLE inmueble
    ADD COLUMN propietario_id BIGINT REFERENCES propietario (id) ON DELETE SET NULL;
CREATE INDEX ix_inmueble_propietario ON inmueble (propietario_id);

-- Un anuncio activo por inmueble y canal; al retirarlo queda en el historial con la fecha de retiro.
CREATE TABLE publicacion_inmueble (
    id                BIGSERIAL PRIMARY KEY,
    inmobiliaria_id   BIGINT        NOT NULL REFERENCES inmobiliaria (id),
    inmueble_id       BIGINT        NOT NULL REFERENCES inmueble (id) ON DELETE CASCADE,
    canal             VARCHAR(12)   NOT NULL CHECK (canal IN ('MARKETPLACE', 'TIKTOK', 'INSTAGRAM', 'OTRO')),
    enlace            VARCHAR(500),
    -- El precio que dice el anuncio: si el precio del inmueble cambia, el anuncio queda «con precio viejo».
    precio_publicado  NUMERIC(15, 2) NOT NULL CHECK (precio_publicado > 0),
    publicado_en      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    retirado_en       TIMESTAMPTZ
);
CREATE UNIQUE INDEX ux_publicacion_activa ON publicacion_inmueble (inmueble_id, canal) WHERE retirado_en IS NULL;
CREATE INDEX ix_publicacion_inmobiliaria ON publicacion_inmueble (inmobiliaria_id) WHERE retirado_en IS NULL;
