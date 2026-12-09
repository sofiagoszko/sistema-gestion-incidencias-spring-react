FROM eclipse-temurin:25-jdk-alpine AS build

WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh ./mvnw -B -ntp dependency:go-offline

COPY src src
RUN sh ./mvnw -B -ntp package -DskipTests \
 && cp target/sgri-*.jar /build/app.jar

FROM eclipse-temurin:25-jre-alpine

RUN addgroup -S -g 10001 sgri \
 && adduser -S -D -H -u 10001 -G sgri sgri \
 && mkdir -p /app/uploads \
 && chown sgri:sgri /app/uploads

WORKDIR /app

COPY --from=build /build/app.jar app.jar

USER 10001:10001

VOLUME /app/uploads

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
