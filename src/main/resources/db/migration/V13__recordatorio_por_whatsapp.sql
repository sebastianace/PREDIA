-- Un recordatorio puede salir por correo (Predia lo envía al aprobarlo) o por WhatsApp (el asesor lo envía desde su
-- número y marca «Ya lo envié»). El historial guarda por qué canal salió.
ALTER TABLE recordatorio
    ADD COLUMN canal VARCHAR(10) NOT NULL DEFAULT 'CORREO' CHECK (canal IN ('CORREO', 'WHATSAPP'));
