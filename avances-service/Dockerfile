# Se construye desde la raíz del proyecto (ver docker-compose.yml):
#   docker build -f avances-service/Dockerfile -t esucar-avances .
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle gradle
COPY usuarios-service/build.gradle.kts usuarios-service/
COPY avances-service/build.gradle.kts avances-service/
COPY avances-service/src avances-service/src
RUN chmod +x gradlew && ./gradlew :avances-service:bootJar --no-daemon -q

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/avances-service/build/libs/avances-service-1.0.0.jar app.jar
ENV PORT=3002 DB_FILE=/app/data/avances.db
EXPOSE 3002
CMD ["java", "-jar", "app.jar"]
