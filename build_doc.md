# Build & Publish Guide – admin-helper

> **Stack:** 
> - Kotlin 2.3.10 
> - KVision 9.4.0 
> - Javalin 7.1.0 
> - Java 23  
> **Modules:** 
> - `:frontend` (Kotlin/JS + webpack) · 
> - `:app` (Kotlin/JVM, port 7070)

---

## Table of Contents

1. [Prerequisites](#1-prerequisites)
2. [Project Structure](#2-project-structure)
3. [Build Lifecycle Overview](#3-build-lifecycle-overview)
4. [Local Development Build](#4-local-development-build)
5. [Production Build](#5-production-build)
6. [Running the App Locally](#6-running-the-app-locally)
7. [Building the Docker Image](#7-building-the-docker-image)
8. [Publishing to a Container Registry](#8-publishing-to-a-container-registry)
   - [Docker Hub](#81-docker-hub)
   - [AWS ECR](#82-aws-ecr)
   - [GCP Artifact Registry](#83-gcp-artifact-registry)
9. [Environment Variables & Configuration](#9-environment-variables--configuration)
10. [Gradle Task Reference](#10-gradle-task-reference)
11. [Troubleshooting](#11-troubleshooting)

---

## 1. Prerequisites

| Tool | Minimum version | Notes |
|------|----------------|-------|
| **JDK** | 23 | e.g. [Eclipse Temurin](https://adoptium.net/) |
| **Docker** | 24+ | Required for image build & publish steps |
| **docker buildx** | bundled with Docker Desktop | Needed for multi-platform builds |
| **Git** | any | — |

> **Node.js is NOT required on your machine.** The Kotlin/JS Gradle plugin
> downloads the correct Node.js version automatically into
> `~/.gradle/nodejs/` on the first build.

---

## 2. Project Structure

```
admin-helper/
├── app/                    # Kotlin/JVM – Javalin backend (port 7070)
│   └── src/main/kotlin/org/example/app/App.kt
├── frontend/               # Kotlin/JS – KVision SPA
│   └── src/jsMain/
│       ├── kotlin/         # KVision component code
│       └── resources/
│           └── index.html
├── gradle/
│   └── libs.versions.toml  # centralised dependency catalogue
├── gradle.properties       # Kotlin / KVision versions, Gradle flags
├── settings.gradle.kts
└── Dockerfile              # Multi-stage production image
```

---

## 3. Build Lifecycle Overview

```
./gradlew :app:installDist
          │
          ├─► :frontend:jsBrowserProductionWebpack   (Kotlin/JS → webpack bundle)
          ├─► :frontend:prodWebjar                   (bundle → META-INF webjar JAR)
          ├─► :app:compileKotlin                     (JVM backend)
          └─► :app:installDist                       (bin/ + lib/ distribution)
```

The `:app` module declares a `runtimeOnly` dependency on
`:frontend:prodWebjarElements`, so running **any** `:app` distribution or
run task automatically triggers the frontend build.

---

## 4. Local Development Build

### 4a. Build only the frontend (dev bundle)

```bash
./gradlew :frontend:devWebjar
```

Output JAR:

```
frontend/build/libs/frontend-1.0.0-SNAPSHOT-dev-webjar.jar
```

Assets inside the JAR are served by Javalin at:

```
/webjars/frontend/1.0.0-SNAPSHOT/<file>
```

### 4b. Run the app with the **dev** frontend

```bash
./gradlew :app:runDev
```

This custom task (defined in `app/build.gradle.kts`) puts the dev webjar
on the classpath instead of the production one. Hot-reload is **not**
included; re-run the task after changing frontend code.

---

## 5. Production Build

### 5a. Build everything (frontend + backend)

```bash
./gradlew :app:installDist
```

Output directory:

```
app/build/install/app/
├── bin/
│   ├── app          # Unix start script
│   └── app.bat      # Windows start script
└── lib/
    ├── app.jar                                   # backend classes
    ├── frontend-1.0.0-SNAPSHOT-prod-webjar.jar   # production SPA
    └── *.jar                                     # all transitive deps
```

### 5b. Build the prod webjar in isolation

```bash
./gradlew :frontend:prodWebjar
```

Output JAR:

```
frontend/build/libs/frontend-1.0.0-SNAPSHOT-prod-webjar.jar
```

---

## 6. Running the App Locally

### From the assembled distribution

```bash
# Build first
./gradlew :app:installDist

# Run
app/build/install/app/bin/app
```

### Via Gradle (prod frontend)

```bash
./gradlew :app:run
```

### Via Gradle (dev frontend)

```bash
./gradlew :app:runDev
```

Open **http://localhost:7070** after startup.  
The KVision SPA is served by Javalin's webjar handler at
`/webjars/frontend/1.0.0-SNAPSHOT/index.html`.

---

## 7. Building the Docker Image

The `Dockerfile` at the project root uses a **two-stage** build:

| Stage | Base image | Purpose |
|-------|-----------|---------|
| `builder` | `eclipse-temurin:23-jdk` | Compile Kotlin/JS + JVM, assemble distribution |
| `runtime` | `eclipse-temurin:23-jre-alpine` | Minimal JRE-only runtime image |

### 7a. Build the image

```bash
docker build -t admin-helper:latest .
```

Add a version tag alongside `latest`:

```bash
docker build -t admin-helper:1.0.0 -t admin-helper:latest .
```

### 7b. Verify the image

```bash
# Check image size
docker images admin-helper

# Run a container locally
docker run --rm -p 7070:7070 admin-helper:latest

# Open in browser
open http://localhost:7070
```

### 7c. Multi-platform build (amd64 + arm64)

Useful for deploying to ARM-based cloud instances (AWS Graviton, Apple M-series CI).

```bash
# One-time setup (if not already done)
docker buildx create --name multi --use

docker buildx build \
  --platform linux/amd64,linux/arm64 \
  --tag admin-helper:latest \
  --push \
  .
```

> `--push` sends directly to the registry; omit it to only build locally
> (requires `--load` and a single `--platform` for local testing).

---

## 8. Publishing to a Container Registry

### 8.1 Docker Hub

```bash
# 1. Log in
docker login

# 2. Tag (replace <dockerhub-username>)
docker tag admin-helper:latest <dockerhub-username>/admin-helper:latest
docker tag admin-helper:latest <dockerhub-username>/admin-helper:1.0.0

# 3. Push
docker push <dockerhub-username>/admin-helper:latest
docker push <dockerhub-username>/admin-helper:1.0.0
```

### 8.2 AWS ECR

```bash
# 1. Authenticate (replace <account-id> and <region>)
aws ecr get-login-password --region <region> \
  | docker login --username AWS \
    --password-stdin <account-id>.dkr.ecr.<region>.amazonaws.com

# 2. Create the repository (first time only)
aws ecr create-repository \
  --repository-name admin-helper \
  --region <region>

# 3. Tag
docker tag admin-helper:latest \
  <account-id>.dkr.ecr.<region>.amazonaws.com/admin-helper:latest

# 4. Push
docker push <account-id>.dkr.ecr.<region>.amazonaws.com/admin-helper:latest
```

### 8.3 GCP Artifact Registry

```bash
# 1. Configure Docker credential helper (one-time)
gcloud auth configure-docker <region>-docker.pkg.dev

# 2. Tag (replace <project-id> and <region>)
docker tag admin-helper:latest \
  <region>-docker.pkg.dev/<project-id>/admin-helper/admin-helper:latest

# 3. Push
docker push \
  <region>-docker.pkg.dev/<project-id>/admin-helper/admin-helper:latest
```

---

## 9. Environment Variables & Configuration

| Variable | Default | Description |
|----------|---------|-------------|
| `PORT` | `7070` | HTTP port Javalin listens on (update `App.kt` if changing) |
| `JAVA_OPTS` | _(none)_ | Extra JVM flags, e.g. `-Xmx512m` |

Pass variables at container start:

```bash
docker run --rm \
  -p 8080:7070 \
  -e JAVA_OPTS="-Xmx512m" \
  admin-helper:latest
```

---

## 10. Gradle Task Reference

| Task | What it does |
|------|-------------|
| `./gradlew :frontend:devWebjar` | Webpack dev bundle → webjar JAR |
| `./gradlew :frontend:prodWebjar` | Webpack prod bundle → webjar JAR |
| `./gradlew :app:runDev` | Run app with dev frontend on classpath |
| `./gradlew :app:run` | Run app with prod frontend on classpath |
| `./gradlew :app:installDist` | Full prod build → `app/build/install/app/` |
| `./gradlew :app:distTar` | Full prod build → `.tar` archive |
| `./gradlew :app:distZip` | Full prod build → `.zip` archive |
| `./gradlew clean` | Delete all `build/` directories |

---

## 11. Troubleshooting

### Gradle configuration-cache issues inside Docker

The `Dockerfile` passes `--no-configuration-cache` to avoid stale cache
entries in the ephemeral Docker build context. If you see configuration
cache errors during a local build, add the same flag:

```bash
./gradlew :app:installDist --no-configuration-cache
```

Or disable it permanently in `gradle.properties`:

```properties
org.gradle.configuration-cache=false
```

### Node.js / webpack download failures

The Kotlin/JS plugin downloads Node.js on first use. If the Docker build
fails on a corporate network with TLS inspection:

1. Pre-download Node.js locally: `./gradlew kotlinNodeJsSetup`
2. Mount your local Gradle cache into the Docker build:

```bash
docker build \
  --build-arg GRADLE_USER_HOME=/root/.gradle \
  --mount=type=cache,target=/root/.gradle \
  -t admin-helper:latest .
```

### `bin/app: not found` inside container

Verify the distribution was assembled correctly before the Docker COPY step:

```bash
# In the builder stage output
docker build --target builder -t admin-helper-builder . \
  && docker run --rm admin-helper-builder ls /workspace/app/build/install/app/bin/
```

### Port already in use

```bash
# Find what is using port 7070
lsof -i :7070

# Or change the host-side port mapping (container still binds 7070)
docker run --rm -p 8080:7070 admin-helper:latest
```

