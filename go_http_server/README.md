# Go HTTP Server

A lightweight Go HTTP server for serving the KVision frontend as a Single Page Application (SPA).

## Purpose

This server provides an alternative to the Javalin backend for serving the KVision frontend assets. It's useful for:

- **Development**: Quick iteration without JVM startup time
- **Microservices**: Separating frontend and backend services
- **Minimal Deployments**: Smaller Docker images and lower memory usage
- **Cross-platform**: Works on any system with Go installed

## Architecture

The server:
1. Serves static files (JavaScript, CSS, fonts, HTML) from the `static/` directory
2. Implements SPA routing by serving `index.html` for all non-asset requests
3. Supports KVision's hash-based routing with `navigo-ng` library
4. Listens on port 7070

## Building

### Manual Build

```bash
# Navigate to go_http_server directory
cd go_http_server

# Build the binary
go build -o server main.go

# Run the server
./server
```

### Via Gradle (Recommended)

Copy development files and run:
```bash
./gradlew :frontend:runGoServerDev
```

Copy production files and run:
```bash
./gradlew :frontend:runGoServerProd
```

## Directory Structure

```
go_http_server/
├── main.go         # Server implementation
├── go.mod          # Go module definition
├── go.sum          # Go dependencies (created on first build)
├── server          # Compiled binary (after running `go build`)
└── static/         # Generated static files (from Gradle tasks)
    ├── index.html
    ├── main.bundle.js
    ├── *.css
    └── ... (other assets)
```

## Preparing Static Files

Before running the server, copy the frontend assets:

```bash
# Development
./gradlew :frontend:copyDevStaticToGo

# Production
./gradlew :frontend:copyProdStaticToGo
```

These tasks:
1. Compile the frontend (Kotlin/JS → JavaScript)
2. Run webpack bundling
3. Copy all assets to `go_http_server/static/`

## Running the Server

### Option 1: Via Gradle (Development)

```bash
./gradlew :frontend:runGoServerDev
```

This automatically:
1. Compiles frontend in development mode
2. Copies assets to `static/`
3. Starts the server
4. Displays logs in console

### Option 2: Via Gradle (Production)

```bash
./gradlew :frontend:runGoServerProd
```

This automatically:
1. Compiles frontend in production mode (minified)
2. Copies assets to `static/`
3. Starts the server
4. Displays logs in console

### Option 3: Manual Execution

After copying static files:

```bash
cd go_http_server
go run main.go
```

### Option 4: Run Compiled Binary

After building:

```bash
cd go_http_server
./server
```

## Access the Application

Open your browser and navigate to:

```
http://localhost:7070
```

The server will serve the SPA frontend with full routing support for hash-based navigation.

## SPA Routing Behavior

- **Asset requests** (`.js`, `.css`, `.png`, `.woff`, etc.): Served directly from disk
- **`/index.html`**: Served directly
- **All other paths**: Served `index.html` to support SPA routing

This allows KVision's `navigo-ng` router to handle URL changes entirely in the browser using hash-based routing (e.g., `/#/dashboard`, `/#/settings`).

## Deployment

### Docker

The server can be containerized:

```dockerfile
FROM golang:1.23-alpine AS builder
WORKDIR /app
COPY . .
RUN go build -o server main.go

FROM alpine:latest
RUN apk --no-cache add ca-certificates
WORKDIR /app
COPY --from=builder /app/server .
COPY --from=builder /app/static ./static
EXPOSE 7070
CMD ["./server"]
```

### Running in Docker

```bash
docker build -t go-http-server .
docker run -p 7070:7070 go-http-server
```

## Performance Characteristics

- **Startup time**: ~100ms (vs ~2-5s for Javalin/JVM)
- **Memory usage**: ~10-20MB (vs ~200MB+ for JVM)
- **Binary size**: ~10-15MB (vs 100MB+ for JVM)
- **Request latency**: Minimal (pure Go)

## Troubleshooting

### Server fails to start: "Static directory does not exist"

**Solution**: Ensure you've copied the static files first:

```bash
./gradlew :frontend:copyProdStaticToGo
cd go_http_server && go run main.go
```

### Port 7070 already in use

**Solution**: Change the port in `main.go` (line 54):

```go
addr := ":8080"  // Change from 7070
```

Then rebuild:

```bash
go run main.go
```

### Assets not loading

**Solution**: Verify assets exist in `static/`:

```bash
ls -la static/
ls -la static/main.bundle.js
```

If missing, re-run the copy task:

```bash
./gradlew :frontend:copyProdStaticToGo
```

### SPA routing not working

**Solution**: Verify you're using hash-based routing in KVision:

```kotlin
// In your KVision app, use hash-based routing
Router.defaultHashCode = "#"
Router.init("/", "hash")  // Use "hash" mode
```

The server automatically serves `index.html` for all unmatched paths, supporting this routing style.

## Development Workflow

1. **Edit frontend code** in `frontend/src/jsMain/`
2. **Run development server** with Gradle:
   ```bash
   ./gradlew :frontend:runGoServerDev
   ```
3. **Refresh browser** after code changes (hot-reload not included)
4. **View logs** in the terminal where Gradle is running

## Production Workflow

1. **Build optimized frontend**:
   ```bash
   ./gradlew :frontend:runGoServerProd
   ```
2. **Test locally** at `http://localhost:7070`
3. **Build Docker image**:
   ```bash
   docker build -t myapp:latest .
   ```
4. **Deploy** to your hosting platform

## Additional Resources

- [Go Standard Library - net/http](https://golang.org/pkg/net/http/)
- [Go File System Interface](https://golang.org/pkg/io/fs/)
- [KVision Routing Documentation](https://kvision.gitbook.io/)
- [Project build_doc.md](../build_doc.md)


