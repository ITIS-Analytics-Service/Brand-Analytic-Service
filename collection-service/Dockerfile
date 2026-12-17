FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

COPY pom.xml .
COPY collection-service/pom.xml collection-service/pom.xml

RUN mvn -N install -DskipTests && \
    mvn -f collection-service/pom.xml dependency:go-offline

COPY collection-service/src collection-service/src

RUN mvn -f collection-service/pom.xml package -DskipTests


FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /workspace/collection-service/target/collection-service.jar /app/app.jar

EXPOSE 8092

ENTRYPOINT ["java", "-jar", "/app/app.jar"]