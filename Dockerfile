# =============================================================================
# Stage 1 – Builder
# Needs a full JDK. The Kotlin/JS Gradle plugin downloads its own Node.js
# automatically, so no separate Node installation is required.
# =============================================================================
FROM eclipse-temurin:23-jdk AS builder

WORKDIR /workspace

# 1. Copy the Gradle wrapper and version catalogue first so that the layer is
#    cached as long as those files don't change.
COPY gradlew gradlew.bat gradle.properties settings.gradle.kts ./
COPY gradle/ gradle/

RUN chmod +x gradlew

# 2. Warm up the Gradle wrapper (downloads the Gradle distribution).
RUN ./gradlew --version --no-daemon

# 3. Copy the rest of the source tree.
COPY . .

# 4. Build the full production distribution:
#    - compiles the KVision frontend with jsBrowserProductionWebpack
#    - packages it as a webjar
#    - compiles the Javalin backend
#    - assembles app/build/install/app/ (bin + lib)
RUN ./gradlew :app:installDist \
        --no-daemon \
        --no-configuration-cache \
        -Dorg.gradle.parallel=true

# =============================================================================
# Stage 2 – Runtime
# Slim JRE-only image – no build tools, no source code.
# =============================================================================
FROM eclipse-temurin:23-jre-alpine AS runtime

# Reduce attack surface
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy only the assembled distribution from the builder
COPY --from=builder --chown=appuser:appgroup \
     /workspace/app/build/install/app/ .

USER appuser

EXPOSE 7070

ENTRYPOINT ["bin/app"]

