package co.predia.seguimiento;

import co.predia.asistente.Formato;
import co.predia.cierre.recordatorios.OrigenTexto;
import co.predia.cierre.recordatorios.ValidadorTextoRecordatorio;
import co.predia.comun.ia.EstadoIa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Redacta el mensaje de WhatsApp para el cliente. La IA recibe SOLO los inmuebles que eligieron las reglas, y su texto se
 * valida en Java (menciona todos, no trae números que no salgan de la lista: precios y habitaciones los pone Java).
 * Si la validación falla, o no hay IA, se usa una plantilla. El asesor revisa el texto antes de enviarlo.
 */
@Component
public class RedactorSeguimiento {

    private static final Logger log = LoggerFactory.getLogger(RedactorSeguimiento.class);
    private static final int LARGO_MAXIMO = 900;

    private static final String INSTRUCCION = """
            Redactas mensajes cortos de WhatsApp, en español colombiano y tuteando, para que un asesor inmobiliario \
            retome la conversación con un cliente que busca vivienda. Recibirás la lista EXACTA de inmuebles que se le \
            pueden ofrecer, con sus datos. Reglas: menciona todos los inmuebles de la lista con su nombre tal cual; \
            copia los precios y las cifras exactamente como están escritos; no menciones ningún inmueble que no esté en \
            la lista; no inventes datos, descuentos, plazos ni promesas; no uses números que no estén en la lista. \
            Sé cálido y breve (máximo 6 líneas), sin emojis, y termina invitando a agendar una visita o a responder. \
            Firma con el nombre del asesor. Si la lista está vacía, no ofrezcas nada: pregunta con amabilidad si sigue \
            buscando y dile que le avisarás cuando entre algo que encaje.""";

    private final ChatClient chatClient;
    private final EstadoIa estadoIa;

    public RedactorSeguimiento(ChatClient.Builder builder, EstadoIa estadoIa) {
        this.chatClient = builder.build();
        this.estadoIa = estadoIa;
    }

    public record Entrada(String cliente, String asesor, String inmobiliaria, String ultimaNota,
                          List<SugeridorInmuebles.Sugerencia> sugerencias) {
    }

    public record Borrador(String texto, OrigenTexto origen) {
    }

    /** Lo que estructura el modelo. */
    record MensajeIa(String mensaje) {
    }

    public Borrador redactar(Entrada e) {
        if (estadoIa.disponible()) {
            try {
                MensajeIa ia = chatClient.prompt().system(INSTRUCCION).user(mensaje(e)).call().entity(MensajeIa.class);
                if (ia != null && ia.mensaje() != null && ia.mensaje().length() <= LARGO_MAXIMO) {
                    var resultado = ValidadorTextoRecordatorio.validar(ia.mensaje(), pedidos(e), List.of(),
                            numerosPermitidos(e));
                    if (resultado.esValido() && !ia.mensaje().isBlank()) {
                        return new Borrador(ia.mensaje().strip(), OrigenTexto.IA);
                    }
                    log.info("El mensaje de la IA no pasó la validación; se usa la plantilla ({} problema(s)).",
                            resultado.problemas().size());
                }
            } catch (Exception ex) {
                log.warn("No se pudo redactar el mensaje con IA; se usa la plantilla: {}", ex.getMessage());
            }
        }
        return plantilla(e);
    }

    static List<ValidadorTextoRecordatorio.Documento> pedidos(Entrada e) {
        return e.sugerencias().stream().map(s -> new ValidadorTextoRecordatorio.Documento(
                s.inmueble().getTitulo(), List.of(s.inmueble().getCodigo()))).toList();
    }

    /** Los únicos números permitidos salen de la lista de inmuebles, del nombre del asesor y de la nota que dictó el asesor. */
    static Set<String> numerosPermitidos(Entrada e) {
        List<String> frases = new ArrayList<>();
        frases.add(e.cliente());
        frases.add(e.asesor());
        frases.add(e.inmobiliaria());
        frases.add(e.ultimaNota() == null ? "" : e.ultimaNota());
        e.sugerencias().forEach(s -> frases.add(descripcion(s.inmueble())));
        return ValidadorTextoRecordatorio.numerosDe(frases);
    }

    static String descripcion(co.predia.inventario.Inmueble i) {
        return i.getTitulo() + " (" + i.getCodigo() + "), " + i.getBarrio() + ", " + i.getHabitaciones()
                + " habitaciones, " + i.getAreaM2().stripTrailingZeros().toPlainString() + " m², "
                + Formato.pesos(i.precioReferencia());
    }

    static Borrador plantilla(Entrada e) {
        StringBuilder t = new StringBuilder();
        t.append("Hola ").append(e.cliente()).append(", ¿cómo estás? Soy ").append(e.asesor()).append(", de ")
                .append(e.inmobiliaria()).append(".\n\n");
        if (e.sugerencias().isEmpty()) {
            t.append("Te escribo para saber si sigues buscando. Por ahora no tengo un inmueble nuevo que encaje con lo ")
                    .append("que me contaste, pero apenas entre uno te aviso.\n\n¿Sigue siendo lo que necesitas?");
        } else {
            t.append(e.sugerencias().size() == 1 ? "Encontré una opción que encaja con lo que buscas:\n"
                    : "Encontré " + e.sugerencias().size() + " opciones que encajan con lo que buscas:\n");
            for (var s : e.sugerencias()) {
                t.append("• ").append(descripcion(s.inmueble())).append('\n');
            }
            t.append("\n¿Te gustaría que agendemos una visita? Cuéntame qué día te queda bien.");
        }
        t.append("\n\n").append(e.asesor());
        return new Borrador(t.toString(), OrigenTexto.PLANTILLA);
    }

    private static String mensaje(Entrada e) {
        StringBuilder sb = new StringBuilder();
        sb.append("Cliente: ").append(e.cliente()).append('\n').append("Asesor: ").append(e.asesor()).append('\n')
                .append("Inmobiliaria: ").append(e.inmobiliaria()).append('\n');
        if (e.ultimaNota() != null && !e.ultimaNota().isBlank()) {
            sb.append("Lo último que dijo el cliente: ").append(e.ultimaNota()).append('\n');
        }
        sb.append("\nInmuebles que se pueden ofrecer:\n");
        if (e.sugerencias().isEmpty()) {
            sb.append("(ninguno)\n");
        }
        e.sugerencias().forEach(s -> sb.append("- ").append(descripcion(s.inmueble())).append('\n'));
        return sb.toString();
    }
}
