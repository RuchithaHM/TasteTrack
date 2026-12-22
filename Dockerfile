# Multi-stage build for hosting TasteTrack Web UI on Render, Railway, Fly.io, or Docker
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/tastetrack-1.0.0.jar /app/tastetrack.jar
COPY frontend /app/frontend
RUN mkdir -p /app/data
ENV PORT=8080
ENV TASTETRACK_DATA_DIR=/app/data
ENV TASTETRACK_FRONTEND_DIR=/app/frontend
EXPOSE 8080
CMD ["sh", "-c", "java -Djava.awt.headless=true -jar /app/tastetrack.jar --web --host=0.0.0.0 --no-browser --data-dir=${TASTETRACK_DATA_DIR} --port=${PORT}"]
