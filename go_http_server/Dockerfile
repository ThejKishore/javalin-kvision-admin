# ---------------------------------------------------------------------------
# Go HTTP Server – minimal Docker image using scratch
#
# Prerequisites (handled by Gradle before docker build):
#   1. Binary compiled with: CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -o server main.go
#   2. Frontend assets copied to: go_http_server/static/
#
# Build:  docker build -t go-http-server .
# Run:    docker run -p 7070:7070 go-http-server
# ---------------------------------------------------------------------------

# scratch has no OS, no shell, no libc – just our statically linked binary.
# Possible because CGO_ENABLED=0 produces a fully self-contained binary.
FROM scratch

# Copy the pre-built static binary
COPY server /server

# Copy the frontend static assets
COPY static/ /static/

# Expose the HTTP port
EXPOSE 7070

# Set working directory so the server resolves ./static relative to /
WORKDIR /

# Run the server binary directly (no shell needed)
ENTRYPOINT ["/server"]

