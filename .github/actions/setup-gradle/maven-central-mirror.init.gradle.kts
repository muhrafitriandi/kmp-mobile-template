// CI only: libraries from Maven Central come from Google's public mirror of it, https://storage-download.googleapis.com/maven-central/index.html.
// Maven Central refuses GitHub's shared runners now and then (HTTP 429), and the cache can't help with a library main
// doesn't have yet (KMP-5403, ADR 0020). setup-gradle copies this file to ~/.gradle/init.d, so every build of the job
// uses it, build-logic included. The project's own repositories, and builds on a developer's machine, don't change.
val mavenCentral = "https://repo.maven.apache.org/maven2"
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

fun RepositoryHandler.useMirror() {
    // Live: also for the repositories that settings.gradle.kts declares later.
    all {
        if (this is MavenArtifactRepository && name != "MavenCentralFallback" && url.toString().trimEnd('/') == mavenCentral) setUrl(mirror)
    }
}

beforeSettings {
    pluginManagement.repositories.useMirror()
    dependencyResolutionManagement.repositories.useMirror()
}

settingsEvaluated {
    // A build without plugin repositories, such as build-logic, asks the Plugin Portal, which sends it on to Maven Central.
    if (pluginManagement.repositories.isEmpty()) {
        pluginManagement.repositories.maven(mirror)
        pluginManagement.repositories.gradlePluginPortal()
    }
    // Asked last: a release so new that the mirror doesn't have it yet.
    dependencyResolutionManagement.repositories.maven {
        name = "MavenCentralFallback"
        setUrl(mavenCentral)
    }
}
