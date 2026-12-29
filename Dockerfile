# Build React frontend
FROM node:22-alpine AS frontend

WORKDIR /app

COPY mis-frontend/package*.json ./

RUN npm ci

COPY mis-frontend/ ./

RUN npm run build


# Build Spring Boot backend
FROM maven:3.9-eclipse-temurin-21 AS backend

WORKDIR /app

COPY ims-backend/pom.xml .

COPY ims-backend/src ./src

COPY --from=frontend /app/dist ./src/main/resources/static

RUN mvn clean package -DskipTests


# Run application
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=backend /app/target/ims-backend-1.0.0.jar app.jar

EXPOSE 10000

ENTRYPOINT ["java", "-jar", "app.jar"]