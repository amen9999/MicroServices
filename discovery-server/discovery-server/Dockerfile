# Image de base contenant Java 17
FROM eclipse-temurin:17-jdk-alpine

# Dossier de travail dans le conteneur
WORKDIR /app

# Copie le fichier JAR du dossier target vers le conteneur
COPY target/*.jar app.jar

# Lance l'application
ENTRYPOINT ["java", "-jar", "app.jar"]