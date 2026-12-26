# ---------- Build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp -DskipTests package

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app

COPY --from=builder /build/target/app.jar /app/app.jar
RUN mkdir -p /app/logs /app/data/files && chown -R app:app /app

USER app

EXPOSE 13375

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
