package co.predia.clientes;

/** En qué punto va la conversación con el cliente. COMPRADO y DESCARTADO sacan al cliente de la bandeja. */
public enum EstadoSeguimiento {
    NUEVO, CONVERSANDO, VISITA_HECHA, CON_OFERTA, COMPRADO, DESCARTADO;

    /** Un cliente cerrado ya no necesita que se le escriba. */
    public boolean estaCerrado() {
        return this == COMPRADO || this == DESCARTADO;
    }
}
