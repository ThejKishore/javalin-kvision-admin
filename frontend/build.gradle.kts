plugins {
    val kotlinVersion: String by System.getProperties()
    kotlin("plugin.serialization") version kotlinVersion
    kotlin("multiplatform") version kotlinVersion
    val kvisionVersion: String by System.getProperties()
    id("io.kvision") version kvisionVersion
}

version = "1.0.0-SNAPSHOT"
group = "com.tk.kvision.example"

// Versions
val kvisionVersion: String by System.getProperties()

kotlin {
    js(IR) {
        browser {
            useEsModules()
            commonWebpackConfig {
                outputFileName = "main.bundle.js"
                sourceMaps = false
            }
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
        binaries.executable()
        compilerOptions {
            target.set("es2015")
        }
    }
    sourceSets["jsMain"].dependencies {
        implementation("io.kvision:kvision:$kvisionVersion")
        implementation("io.kvision:kvision-fontawesome:$kvisionVersion")
        implementation("io.kvision:kvision-bootstrap-icons:$kvisionVersion")
        implementation("io.kvision:kvision-chart:$kvisionVersion")
        implementation("io.kvision:kvision-tabulator:$kvisionVersion")
        implementation("io.kvision:kvision-ktml:$kvisionVersion")
        implementation("io.kvision:kvision-routing-navigo-ng:$kvisionVersion")
        implementation("io.kvision:kvision-tailwindcss:$kvisionVersion")
    }
    sourceSets["jsTest"].dependencies {
        implementation(kotlin("test-js"))
        implementation("io.kvision:kvision-testutils:$kvisionVersion")
    }
}

// ---------------------------------------------------------------------------
// Outgoing configurations – consumed by :app (or any other JVM subproject)
// ---------------------------------------------------------------------------
val devWebjarElements by configurations.creating {
    isCanBeConsumed = true
    isCanBeResolved = false
    description = "Development webjar artifact produced by jsBrowserDevelopmentWebpack"
}

val prodWebjarElements by configurations.creating {
    isCanBeConsumed = true
    isCanBeResolved = false
    description = "Production webjar artifact produced by jsBrowserProductionWebpack"
}

// ---------------------------------------------------------------------------
// Webjar tasks
// ---------------------------------------------------------------------------

/**
 * Packages the development webpack output (build/kotlin-webpack/js/developmentExecutable/)
 * into a JAR at META-INF/resources/webjars/<name>/<version>/ so that Javalin's
 * enableWebjars() can serve it.
 *
 * Run:  ./gradlew :frontend:devWebjar
 */
val devWebjar by tasks.registering(Jar::class) {
    group = "build"
    description = "Packages the KVision development webpack bundle as a webjar"
    dependsOn("jsBrowserDevelopmentWebpack")
    archiveClassifier.set("dev-webjar")

    // Webpack bundles (main.bundle.js, vendor chunks, fonts, …)
    // The Kotlin/JS plugin writes output to kotlin-webpack/js/, NOT dist/js/
    from(layout.buildDirectory.dir("kotlin-webpack/js/developmentExecutable")) {
        into("META-INF/resources/webjars/${project.name}/${project.version}")
    }
    // index.html processed by jsProcessResources (transitively run before
    // jsBrowserDevelopmentWebpack, so the file is guaranteed to exist here)
    from(layout.buildDirectory.dir("processedResources/js/main")) {
        include("index.html")
        into("META-INF/resources/webjars/${project.name}/${project.version}")
    }
}

/**
 * Packages the production webpack output (build/kotlin-webpack/js/productionExecutable/)
 * into a JAR at META-INF/resources/webjars/<name>/<version>/ so that Javalin's
 * enableWebjars() can serve it.
 *
 * Run:  ./gradlew :frontend:prodWebjar
 */
val prodWebjar by tasks.registering(Jar::class) {
    group = "build"
    description = "Packages the KVision production webpack bundle as a webjar"
    dependsOn("jsBrowserProductionWebpack")
    archiveClassifier.set("prod-webjar")

    // Webpack bundles (main.bundle.js, vendor chunks, fonts, …)
    from(layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable")) {
        into("META-INF/resources/webjars/${project.name}/${project.version}")
    }
    // index.html processed by jsProcessResources
    from(layout.buildDirectory.dir("processedResources/js/main")) {
        include("index.html")
        into("META-INF/resources/webjars/${project.name}/${project.version}")
    }
}

// Register the JARs as artifacts on the outgoing configurations
artifacts {
    add(devWebjarElements.name, devWebjar)
    add(prodWebjarElements.name, prodWebjar)
}

// ---------------------------------------------------------------------------
// Task ordering constraints
//
// jsBrowserDevelopmentWebpack and jsBrowserProductionWebpack (and their
// compileSync prerequisites) all share the same webpack working directory:
//   build/js/packages/admin-helper-frontend/
//
// When both dev and prod builds land in the same Gradle task graph (e.g.
// :app:run triggers prodWebjar while :app:runDev is also configured),
// Gradle's task-validation detects that each webpack task reads files
// written by the *other* compileSync task without a declared ordering.
//
// mustRunAfter tells Gradle: "if both tasks execute, run them in this order"
// without adding a hard dependency (i.e. neither task *forces* the other
// to execute).
// ---------------------------------------------------------------------------
tasks.named("jsBrowserDevelopmentWebpack") {
    mustRunAfter("jsProductionExecutableCompileSync")
}
tasks.named("jsBrowserProductionWebpack") {
    mustRunAfter("jsDevelopmentExecutableCompileSync")
}

// ---------------------------------------------------------------------------
// Go HTTP Server Tasks
// Copy static content to go_http_server/static for serving via Go server
// ---------------------------------------------------------------------------

/**
 * Copies development webpack output to go_http_server/static directory
 * for serving via the Go HTTP server.
 *
 * Run:  ./gradlew :frontend:copyDevStaticToGo
 */
val copyDevStaticToGo by tasks.registering(Copy::class) {
    group = "build"
    description = "Copies development webpack output to go_http_server/static"
    dependsOn("jsBrowserDevelopmentWebpack")

    // Single destination for all sources
    into(rootProject.file("go_http_server/static"))

    // Webpack bundles (main.bundle.js, vendor chunks, fonts, …)
    from(layout.buildDirectory.dir("kotlin-webpack/js/developmentExecutable"))

    // index.html from processed resources
    from(layout.buildDirectory.dir("processedResources/js/main")) {
        include("index.html")
    }

    doFirst { println("Copying development static files to go_http_server/static...") }
    doLast  { println("Development static files copied successfully!") }
}

/**
 * Copies production webpack output to go_http_server/static directory
 * for serving via the Go HTTP server.
 *
 * Run:  ./gradlew :frontend:copyProdStaticToGo
 */
val copyProdStaticToGo by tasks.registering(Copy::class) {
    group = "build"
    description = "Copies production webpack output to go_http_server/static"
    dependsOn("jsBrowserProductionWebpack")

    // Single destination for all sources
    into(rootProject.file("go_http_server/static"))

    // Webpack bundles (minified)
    from(layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable"))

    // index.html from processed resources
    from(layout.buildDirectory.dir("processedResources/js/main")) {
        include("index.html")
    }

    doFirst { println("Copying production static files to go_http_server/static...") }
    doLast  { println("Production static files copied successfully!") }
}

/**
 * Builds the Go HTTP server binary (CGO_ENABLED=0 avoids the macOS/Go-1.22 LC_UUID
 * dyld crash that occurs with `go run` and cgo-linked binaries).
 *
 * Run:  ./gradlew :frontend:buildGoServer
 */
/**
 * Builds a macOS-native binary for local execution.
 * CGO_ENABLED=0 avoids the macOS/Go-1.22 LC_UUID dyld crash.
 *
 * Run:  ./gradlew :frontend:buildGoServer
 */
val buildGoServer by tasks.registering(Exec::class) {
    group = "build"
    description = "Compiles the Go HTTP server binary for the current OS (used by runGoServer* tasks)"
    doNotTrackState("Compiles external Go binary")
    workingDir(rootProject.file("go_http_server"))
    commandLine("/bin/zsh", "-lc", "CGO_ENABLED=0 go build -o server main.go")
}

/**
 * Cross-compiles a linux/amd64 static binary for the Docker scratch image.
 * The output is named 'server' and placed in go_http_server/ next to the Dockerfile.
 *
 * Run:  ./gradlew :frontend:buildGoServerLinux
 */
val buildGoServerLinux by tasks.registering(Exec::class) {
    group = "build"
    description = "Cross-compiles the Go HTTP server as a linux/amd64 static binary for Docker scratch"
    doNotTrackState("Cross-compiles Go binary for Linux")
    workingDir(rootProject.file("go_http_server"))
    // GOOS=linux GOARCH=amd64 targets the Docker scratch base image
    commandLine("/bin/zsh", "-lc", "CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -o server main.go")
}

/**
 * Runs the Go HTTP server with development static files.
 * Copies dev webpack output first, then starts the server on port 7070.
 *
 * Run:  ./gradlew :frontend:runGoServerDev
 */
val runGoServerDev by tasks.registering(Exec::class) {
    group = "application"
    description = "Runs the Go HTTP server with development static files"
    dependsOn(copyDevStaticToGo, buildGoServer)

    // Mark this task as not compatible with configuration cache
    doNotTrackState("Runs external Go process")

    // Run the pre-built binary (not `go run`) to avoid the macOS/Go-1.22 LC_UUID crash
    workingDir(rootProject.file("go_http_server"))
    commandLine("./server")
}

/**
 * Runs the Go HTTP server with production static files.
 * Copies prod webpack output first, then starts the server on port 7070.
 *
 * Run:  ./gradlew :frontend:runGoServerProd
 */
val runGoServerProd by tasks.registering(Exec::class) {
    group = "application"
    description = "Runs the Go HTTP server with production static files"
    dependsOn(copyProdStaticToGo, buildGoServer)

    // Mark this task as not compatible with configuration cache
    doNotTrackState("Runs external Go process")

    // Run the pre-built binary (not `go run`) to avoid the macOS/Go-1.22 LC_UUID crash
    workingDir(rootProject.file("go_http_server"))
    commandLine("./server")
}

/**
 * Full Docker pipeline for the Go HTTP server (production):
 *   1. jsBrowserProductionWebpack  – compile the KVision SPA
 *   2. copyProdStaticToGo          – copy bundle + index.html to go_http_server/static/
 *   3. buildGoServerLinux          – cross-compile a linux/amd64 static binary
 *   4. docker build                – assemble the scratch image
 *
 * Run:   ./gradlew :frontend:dockerBuildGoServer
 * Then:  docker-compose -f go_http_server/docker-compose.yml up
 *   or:  docker run -p 7070:7070 go-http-server:latest
 */
val dockerBuildGoServer by tasks.registering(Exec::class) {
    group = "build"
    description = "Builds the Docker scratch image for the Go HTTP server (production bundle)"
    dependsOn(copyProdStaticToGo, buildGoServerLinux)
    doNotTrackState("Runs docker build")
    workingDir(rootProject.file("go_http_server"))
    commandLine("/bin/zsh", "-lc", "docker build -t go-http-server:latest .")
}

