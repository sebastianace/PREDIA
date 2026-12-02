# Backend de Predia. Se construye con: docker compose -f docker-compose.prod.yml build
# Etapa 1: compila el jar (con las dependencias de Maven en caché entre construcciones).
FROM eclipse-temurin:21-jdk AS compilar
WORKDIR /predia
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package && cp target/predia-*.jar /predia/predia.jar

# Etapa 2: imagen final. Tesseract con el idioma español es necesario para leer los PDF escaneados (OCR);
# libtesseract-dev aporta el enlace libtesseract.so que busca la librería tess4j.
FROM eclipse-temurin:21-jre
RUN apt-get update \
 && apt-get install -y --no-install-recommends tesseract-ocr tesseract-ocr-spa libtesseract-dev curl \
 && rm -rf /var/lib/apt/lists/* \
 && ls /usr/share/tesseract-ocr/*/tessdata/spa.traineddata
ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata
RUN useradd --system --create-home --uid 10001 predia
WORKDIR /app
COPY --from=compilar /predia/predia.jar /app/predia.jar
USER predia
EXPOSE 8080
# El proxy (Caddy) está delante: confía en sus cabeceras X-Forwarded-*.
ENV SERVER_FORWARD_HEADERS_STRATEGY=framework
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD curl -fsS http://localhost:8080/api/sistema/salud || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/predia.jar"]
