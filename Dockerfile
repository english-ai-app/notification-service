FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/*.jar app.jar
COPY docker-entrypoint.sh /app/docker-entrypoint.sh

RUN chmod +x /app/docker-entrypoint.sh

EXPOSE 9009

ENTRYPOINT ["/app/docker-entrypoint.sh"]