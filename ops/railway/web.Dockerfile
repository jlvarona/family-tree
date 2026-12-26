FROM azul/zulu-openjdk:21 AS build
# Kotlin's Linux Node.js distribution links against libatomic.
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
COPY . .
RUN bash gradlew --no-daemon --max-workers=2 :app:webApp:wasmJsBrowserDistribution \
    && cd app/webApp/build/dist/wasmJs/productionExecutable \
    && test -s webApp.js && rm config.json && find . -name '*.map' -delete

FROM caddy:2-alpine
COPY ops/railway/Caddyfile /etc/caddy/Caddyfile
COPY --from=build /workspace/app/webApp/build/dist/wasmJs/productionExecutable/ /srv/
EXPOSE 8080
