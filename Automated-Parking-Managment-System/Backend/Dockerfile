FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data && chown 1000:1000 /app/data
COPY --from=build /build/target/*.jar /app/app.jar
USER 1000:1000
EXPOSE 7860
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
