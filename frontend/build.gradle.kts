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

