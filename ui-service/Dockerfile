FROM eclipse-temurin:17-jre
WORKDIR /app
ARG JAR_FILE=target/ui-service-1.0.0-SNAPSHOT.jar
COPY ${JAR_FILE} app.jar
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
