package co.predia.comun.seguridad;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Con el perfil «produccion» (SPRING_PROFILES_ACTIVE=produccion) Predia se niega a arrancar si quedó alguna
 * configuración de desarrollo: datos de demo, contraseña de base de datos de ejemplo, secreto del JWT de ejemplo,
 * Swagger encendido o enlaces sin HTTPS. Es mejor un arranque que falla con el motivo claro que un servidor expuesto
 * con la clave de la guía.
 */
@Component
@Profile("produccion")
public class ValidadorProduccion implements InitializingBean {

    /** Valores que aparecen en .env.example o en la documentación: nunca valen en producción. */
    private static final Set<String> CLAVES_DE_EJEMPLO = Set.of("predia", "postgres", "password", "123456", "admin");

    private final Environment entorno;

    public ValidadorProduccion(Environment entorno) {
        this.entorno = entorno;
    }

    @Override
    public void afterPropertiesSet() {
        List<String> problemas = problemas(entorno);
        if (!problemas.isEmpty()) {
            throw new IllegalStateException(co.predia.comun.Producto.NOMBRE + " no arranca en producción con esta configuración:\n"
                    + problemas.stream().map(p -> " - " + p).collect(Collectors.joining("\n")));
        }
    }

    /**
     * Una instalación en casa (docs/INSTALACION_EN_CASA.md) se usa dentro de la red Wi-Fi, sin dominio ni certificado:
     * ahí se acepta http://, pero solo con una dirección que no sale a internet (localhost, 10.x, 192.168.x, 172.16–31.x,
     * un nombre sin puntos o terminado en .local). Con una dirección pública sigue exigiéndose https://.
     */
    static boolean esHttpDeRedLocal(String url) {
        if (url == null || !url.startsWith("http://")) {
            return false;
        }
        String resto = url.substring("http://".length());
        String host = resto.split("[/:?#]", 2)[0].toLowerCase();
        if (host.isEmpty()) {
            return false;
        }
        if (host.equals("localhost") || host.endsWith(".local") || !host.contains(".")) {
            return true;
        }
        if (host.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
            String[] n = host.split("\\.");
            int a = Integer.parseInt(n[0]);
            int b = Integer.parseInt(n[1]);
            return a == 10 || a == 127 || (a == 192 && b == 168) || (a == 172 && b >= 16 && b <= 31);
        }
        return false;
    }

    static List<String> problemas(Environment e) {
        List<String> problemas = new ArrayList<>();

        if (e.getProperty("predia.demo.habilitada", Boolean.class, true)) {
            problemas.add("DEMO_HABILITADA debe ser false: la demo siembra usuarios ficticios con una contraseña conocida.");
        }
        if (e.getProperty("springdoc.swagger-ui.enabled", Boolean.class, false)
                || e.getProperty("springdoc.api-docs.enabled", Boolean.class, false)) {
            problemas.add("PREDIA_SWAGGER debe estar apagado: publica el mapa completo de la API.");
        }

        String clave = e.getProperty("spring.datasource.password", "");
        if (clave.length() < 12 || CLAVES_DE_EJEMPLO.contains(clave.toLowerCase())) {
            problemas.add("DB_PASSWORD es la de ejemplo o tiene menos de 12 caracteres. Usa una aleatoria "
                    + "(openssl rand -base64 24).");
        }

        String secreto = e.getProperty("predia.jwt.secreto", "");
        if (secreto.toLowerCase().contains("cambia-este-valor") || secreto.toLowerCase().contains("solo-para-pruebas")
                || secreto.chars().distinct().count() < 12) {
            problemas.add("JWT_SECRET parece de ejemplo o poco aleatorio. Genera uno con: openssl rand -base64 48");
        }

        String url = e.getProperty("predia.usuarios.url-publica", "");
        if (!url.startsWith("https://") && !esHttpDeRedLocal(url)) {
            problemas.add("PREDIA_URL_PUBLICA debe empezar por https:// (los enlaces de invitación llevan un token). "
                    + "Solo se acepta http:// en una instalación en casa, con una dirección de la red local.");
        }
        return problemas;
    }
}
