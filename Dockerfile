FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew

COPY src ./src
# Reuse the wrapper, dependency artifacts and cacheable task outputs on the Jenkins agent.
RUN --mount=type=cache,id=narackrock-backend-gradle,target=/root/.gradle,sharing=locked \
    ./gradlew --no-daemon --build-cache bootJar
RUN cp build/libs/*.jar /tmp/app.jar \
    && java -Djarmode=tools -jar /tmp/app.jar extract --layers --destination /workspace/extracted

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache curl

RUN addgroup -S -g 10001 adlips \
    && adduser -S -D -H -u 10001 -G adlips adlips

WORKDIR /app
# Retain the dependency layers when only application classes change.
COPY --link --from=builder --chown=10001:10001 /workspace/extracted/dependencies/ ./
COPY --link --from=builder --chown=10001:10001 /workspace/extracted/spring-boot-loader/ ./
COPY --link --from=builder --chown=10001:10001 /workspace/extracted/snapshot-dependencies/ ./
COPY --link --from=builder --chown=10001:10001 /workspace/extracted/application/ ./

USER 10001:10001
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
