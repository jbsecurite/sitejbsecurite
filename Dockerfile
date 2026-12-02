# ---------------------------------------------------------------------------
# JB Sécurité – site vitrine + back-office (Spring Boot 3.3, Java 17)
#
# Construction :  docker build -t jb-securite .
# Lancement    :  docker compose up -d   (voir docker-compose.yml)
#
# Données persistantes (base H2 + médiathèque) : /app/data, à monter en volume.
# Réglages sensibles passés par variables d'environnement, jamais dans l'image :
#   ADMIN_EMAIL, ADMIN_PASSWORD_HASH, MAIL_HOST, MAIL_PORT, MAIL_USERNAME,
#   MAIL_PASSWORD, MAIL_FROM, DEVIS_NOTIFY_EMAIL, TWO_FACTOR_EMAIL, APP_PUBLIC_URL
# ---------------------------------------------------------------------------

# ---- 1. Compilation --------------------------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Dépendances d'abord : cette couche reste en cache tant que pom.xml ne change pas.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B -DskipTests package \
 && cp target/front-office-*.jar /build/app.jar

# ---- 2. Exécution ----------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Heure de Paris (dates des devis / candidatures dans les logs et les e-mails).
RUN apk add --no-cache tzdata
ENV TZ=Europe/Paris \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"

COPY --from=build /build/app.jar app.jar

# Base H2 (./data/jb-securite) et fichiers de la médiathèque (./data/media).
RUN mkdir -p /app/data/media
VOLUME ["/app/data"]

EXPOSE 8080

# Le conteneur est déclaré « unhealthy » si la page d'accueil ne répond plus.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -q -O /dev/null http://localhost:8080/ || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
