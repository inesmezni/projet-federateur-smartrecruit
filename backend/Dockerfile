# Étape 1 : compilation (les tests sont exécutés par la CI)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline -Dcheckstyle.skip
COPY src ./src
RUN mvn -B -q package -DskipTests -Dcheckstyle.skip

# Étape 2 : image finale, sans Maven ni code source
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S smartrecruit && adduser -S smartrecruit -G smartrecruit && mkdir -p /data/cv && chown -R smartrecruit:smartrecruit /data
COPY --from=build /build/target/smartrecruit-backend-*.jar app.jar
USER smartrecruit
ENV CV_UPLOAD_DIR=/data/cv
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
