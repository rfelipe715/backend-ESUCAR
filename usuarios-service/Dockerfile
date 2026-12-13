# Se construye desde la raíz del proyecto (ver docker-compose.yml):
#   docker build -f usuarios-service/Dockerfile -t esucar-usuarios .
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle gradle
COPY usuarios-service/build.gradle.kts usuarios-service/
COPY avances-service/build.gradle.kts avances-service/
COPY usuarios-service/src usuarios-service/src
RUN chmod +x gradlew && ./gradlew :usuarios-service:bootJar --no-daemon -q

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/usuarios-service/build/libs/usuarios-service-1.0.0.jar app.jar
ENV PORT=3001 DB_FILE=/app/data/usuarios.db
EXPOSE 3001
CMD ["java", "-jar", "app.jar"]
