FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /workspace

COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/pom.xml

RUN mvn -N install -DskipTests && \
    mvn -f api-gateway/pom.xml dependency:go-offline

COPY api-gateway/src api-gateway/src

RUN mvn -f api-gateway/pom.xml package -DskipTests


FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /workspace/api-gateway/target/api-gateway.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]