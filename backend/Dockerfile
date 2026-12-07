FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B -ntp package

FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends tesseract-ocr tesseract-ocr-eng fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system tenantflow \
    && useradd --system --gid tenantflow tenantflow
WORKDIR /app
COPY --from=build /app/target/tenantflow-1.0.0.jar app.jar
USER tenantflow
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
