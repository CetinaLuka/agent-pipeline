# Produkcijska slika: isti .jar, ki je šel skozi cevovod (gradi se v izdaja.yml iz artefakta).
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY potni-nalogi-1.0.0.jar app.jar
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
