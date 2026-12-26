FROM azul/zulu-openjdk:21 AS build
WORKDIR /workspace
COPY . .
RUN bash gradlew --no-daemon --max-workers=2 :server:installDist

FROM eclipse-temurin:21-jre
WORKDIR /opt/family-tree
COPY --from=build /workspace/server/build/install/server/ ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["/opt/family-tree/bin/server"]
