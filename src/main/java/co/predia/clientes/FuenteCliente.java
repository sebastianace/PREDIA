package co.predia.clientes;

/** De dónde llegó el cliente: el anuncio o la persona que lo trajo. */
public enum FuenteCliente {
    MARKETPLACE("Facebook Marketplace"), TIKTOK("TikTok"), INSTAGRAM("Instagram"), REFERIDO("Referido"), OTRO("Otro");

    private final String etiqueta;

    FuenteCliente(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }
}
