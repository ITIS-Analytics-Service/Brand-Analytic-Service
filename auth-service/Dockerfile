FROM maven:3.9-eclipse-temurin-21 as builder

WORKDIR /workspace

COPY pom.xml .
COPY auth-service/pom.xml auth-service/pom.xml

RUN mvn -N install -DskipTests && \
    mvn -f auth-service/pom.xml dependency:go-offline

COPY auth-service/src auth-service/src

RUN mvn -f auth-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /workspace/auth-service/target/auth-service.jar /app/app.jar

EXPOSE 8091

ENTRYPOINT ["java", "-jar", "/app/app.jar"]