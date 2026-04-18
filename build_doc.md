# Build & Publish Guide – admin-helper

> **Stack:** 
> - Kotlin 2.3.10 
> - KVision 9.4.0 
> - Javalin 7.1.0 
> - Java 23
> - Go 1.23+ (optional, for Go HTTP server)  
> **Modules:** 
> - `:frontend` (Kotlin/JS + webpack) · 
> - `:app` (Kotlin/JVM, port 7070)
> - `go_http_server` (Go HTTP server alternative, port 7070)

---

## Table of Contents

1. [Prerequisites](#1-prerequisites)
2. [Project Structure](#2-project-structure)
3. [Build Lifecycle Overview](#3-build-lifecycle-overview)
4. [Local Development Build](#4-local-development-build)
5. [Production Build](#5-production-build)
6. [Running the App Locally](#6-running-the-app-locally)
7. [Go HTTP Server (Alternative)](#7-go-http-server-alternative)
8. [Building the Docker Image](#8-building-the-docker-image)
9. [Publishing to a Container Registry](#9-publishing-to-a-container-registry)
   - [Docker Hub](#91-docker-hub)
   - [AWS ECR](#92-aws-ecr)
   - [GCP Artifact Registry](#93-gcp-artifact-registry)
10. [Environment Variables & Configuration](#10-environment-variables--configuration)
11. [Gradle Task Reference](#11-gradle-task-reference)
12. [Troubleshooting](#12-troubleshooting)

---

## 1. Prerequisites

| Tool | Minimum version | Notes |
|------|----------------|-------|
| **JDK** | 23 | e.g. [Eclipse Temurin](https://adoptium.net/) |
| **Docker** | 24+ | Required for image build & publish steps |
| **docker buildx** | bundled with Docker Desktop | Needed for multi-platform builds |
| **Git** | any | — |
| **Go** | 1.23+ | Optional, only for Go HTTP server alternative |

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
├── go_http_server/         # Go HTTP server alternative
│   ├── main.go             # Go server implementation
│   ├── go.mod              # Go module definition
│   └── static/             # Generated static files (build output)
├── gradle/
│   └── libs.versions.toml  # centralised dependency catalogue
├── gradle.properties       # Kotlin / KVision versions, Gradle flags
├── settings.gradle.kts
├── Dockerfile              # Multi-stage production image
├── docker-compose.yml      # Docker Compose orchestration
└── build_doc.md            # This file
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

## 7. Go HTTP Server (Alternative)

Instead of using Javalin, you can serve the frontend using a lightweight Go HTTP server.
This server serves the same frontend assets and provides SPA routing support.

### 7a. Copy frontend assets to Go server (development)

```bash
./gradlew :frontend:copyDevStaticToGo
```

This copies the webpack development output to `go_http_server/static/` along with `index.html`.

### 7b. Copy frontend assets to Go server (production)

```bash
./gradlew :frontend:copyProdStaticToGo
```

This copies the webpack production output to `go_http_server/static/` along with `index.html`.

### 7c. Run the Go server (development - via Gradle)

```bash
./gradlew :frontend:runGoServerDev
```

This task:
1. Compiles the frontend in development mode
2. Copies static files to `go_http_server/static/`
3. Starts the Go server on `http://localhost:7070`

### 7d. Run the Go server (production - via Gradle)

```bash
./gradlew :frontend:runGoServerProd
```

This task:
1. Compiles the frontend in production mode
2. Copies static files to `go_http_server/static/`
3. Starts the Go server on `http://localhost:7070`

### 7e. Run the Go server manually

After copying static files with the above Gradle tasks, you can run the Go server directly:

```bash
cd go_http_server
go run main.go
```

Or build and run the Go binary:

```bash
cd go_http_server
go build -o server main.go
./server
```

### 7f. Go Server Features

- **SPA Routing**: All non-asset requests are routed to `index.html` for hash-based routing support
- **Asset Serving**: JavaScript, CSS, fonts, and other static files are served efficiently
- **Minimal Dependencies**: Pure Go, no external dependencies
- **Cross-platform**: Works on Linux, macOS, and Windows

### Go Server Architecture

The Go server (`go_http_server/main.go`):
1. Creates a file server from the `static/` directory
2. Intercepts all requests
3. Serves static files directly if they exist
4. Routes all other requests to `index.html` for SPA navigation
5. Listens on port 7070

---

## 8. Building the Docker Image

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

### 8d. Using docker-compose

You can also use docker-compose to build and run the image:

```bash
# Build and start the container
docker-compose up --build

# Run in background
docker-compose up -d --build

# View logs
docker-compose logs -f

# Stop services
docker-compose down

# Clean up images
docker-compose down --rmi all
```

---

## 9. Publishing to a Container Registry

### 9.1 Docker Hub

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

### 9.2 AWS ECR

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

### 9.3 GCP Artifact Registry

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

## 10. Environment Variables & Configuration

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

## 11. Gradle Task Reference

| Task | What it does |
|------|-------------|
| `./gradlew :frontend:jsBrowserDevelopmentWebpack` | Compile Kotlin/JS in dev mode → webpack bundle |
| `./gradlew :frontend:jsBrowserProductionWebpack` | Compile Kotlin/JS in prod mode → webpack bundle |
| `./gradlew :frontend:devWebjar` | Webpack dev bundle → webjar JAR |
| `./gradlew :frontend:prodWebjar` | Webpack prod bundle → webjar JAR |
| `./gradlew :frontend:copyDevStaticToGo` | Copy dev webpack output to `go_http_server/static/` |
| `./gradlew :frontend:copyProdStaticToGo` | Copy prod webpack output to `go_http_server/static/` |
| `./gradlew :frontend:runGoServerDev` | Build frontend (dev) + copy + run Go server |
| `./gradlew :frontend:runGoServerProd` | Build frontend (prod) + copy + run Go server |
| `./gradlew :app:runDev` | Run Javalin app with dev frontend on classpath |
| `./gradlew :app:run` | Run Javalin app with prod frontend on classpath |
| `./gradlew :app:shadowJar` | Build fat JAR with all dependencies included |
| `./gradlew :app:installDist` | Full prod build → `app/build/install/app/` |
| `./gradlew :app:distTar` | Full prod build → `.tar` archive |
| `./gradlew :app:distZip` | Full prod build → `.zip` archive |
| `./gradlew clean` | Delete all `build/` directories |

---

## 12. Troubleshooting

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

### Go server static files not found

```bash
# Ensure you've run the copy task first
./gradlew :frontend:copyProdStaticToGo

# Verify static files were copied
ls -la go_http_server/static/

# Run the Go server manually to see logs
cd go_http_server && go run main.go
```

### Webpack CSS/Font loader errors

If you see errors like "Module parse failed: Unexpected token" for CSS files:

1. Check `frontend/webpack.config.d/` for CSS loader configuration
2. Ensure all `*.js` webpack config files are present
3. Run `./gradlew clean` and rebuild:

```bash
./gradlew clean :frontend:jsBrowserProductionWebpack
```

### Go module initialization issues

If you encounter Go module issues:

```bash
cd go_http_server
go mod tidy
go run main.go
```

---

## Quick Start Guides

### Fastest Development Setup (Javalin + Dev Frontend)

```bash
./gradlew :app:runDev
# Server at http://localhost:7070
```

### Production Deployment (Javalin + Docker)

```bash
# Build and run
docker-compose up --build

# Or manually:
./gradlew :app:shadowJar
docker build -t admin-helper:latest .
docker run -p 7070:7070 admin-helper:latest
```

### Alternative: Go Server (Development)

```bash
./gradlew :frontend:runGoServerDev
# Server at http://localhost:7070
```

### Alternative: Go Server (Production)

```bash
./gradlew :frontend:runGoServerProd
# Server at http://localhost:7070
```

