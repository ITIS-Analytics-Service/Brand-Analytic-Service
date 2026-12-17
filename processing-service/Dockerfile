FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

COPY pom.xml .
COPY processing-service/pom.xml processing-service/pom.xml

RUN mvn -N install -DskipTests && \
    mvn -f processing-service/pom.xml dependency:go-offline

COPY processing-service/src processing-service/src

RUN mvn -f processing-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /workspace/processing-service/target/processing-service.jar /app/app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
