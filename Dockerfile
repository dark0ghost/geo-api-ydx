FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon installDist

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/install/*/ /app/
EXPOSE 8080
ENTRYPOINT ["/app/bin/kotlin-ai-coding"]
