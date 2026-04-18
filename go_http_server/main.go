package main

import (
	"log"
	"net/http"
	"os"
	"path/filepath"
	"strings"
)

// StaticDir is the directory where the frontend static content is served from
var StaticDir = "./static"

func main() {
	// Verify the static directory exists
	if _, err := os.Stat(StaticDir); os.IsNotExist(err) {
		log.Fatalf("Static directory does not exist: %s\n", StaticDir)
	}

	// Create a file server from the static directory
	fsys := os.DirFS(StaticDir)
	fileServer := http.FileServer(http.FS(fsys))

	// Custom handler for SPA routing:
	// 1. Serve static files (JS, CSS, fonts, etc.)
	// 2. Serve index.html for all other requests (hash-based routing with navigo-ng)
	http.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		path := strings.TrimPrefix(r.URL.Path, "/")

		// Check if the requested file exists on disk
		fullPath := filepath.Join(StaticDir, path)
		if info, err := os.Stat(fullPath); err == nil && !info.IsDir() {
			// File exists, serve it directly
			fileServer.ServeHTTP(w, r)
			return
		}

		// For all other requests (including non-existent paths),
		// serve index.html for SPA hash-based routing
		http.ServeFile(w, r, filepath.Join(StaticDir, "index.html"))
	})

	addr := ":7070"
	log.Printf("Starting HTTP server on %s, serving static files from: %s\n", addr, StaticDir)
	log.Fatal(http.ListenAndServe(addr, nil))
}
