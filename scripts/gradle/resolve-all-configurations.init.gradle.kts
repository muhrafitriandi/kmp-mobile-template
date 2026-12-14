// Used by scripts/update-verification-metadata.sh: resolves every resolvable configuration of every project, iOS klibs
// included, so --write-verification-metadata records artifacts that no task on this host would download. Each
// configuration is resolved twice: its own variant, and the Compose resources of its dependencies (kotlin_resources.zip,
// which only the iOS resource tasks ask for).
val multiplatformResources = "kotlin-multiplatformresources"

allprojects {
    tasks.register("resolveAllConfigurations") {
        notCompatibleWithConfigurationCache("resolves configurations at execution time")
        doLast {
            val configurations = project.configurations.filter { it.isCanBeResolved } + project.buildscript.configurations.filter { it.isCanBeResolved }
            configurations.forEach { configuration ->
                runCatching {
                    configuration.incoming.artifactView { lenient(true) }.files.files
                    configuration.incoming.artifactView {
                        lenient(true)
                        withVariantReselection()
                        attributes {
                            attribute(Usage.USAGE_ATTRIBUTE, project.objects.named(Usage::class.java, multiplatformResources))
                            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, project.objects.named(LibraryElements::class.java, multiplatformResources))
                        }
                    }.files.files
                }.onFailure { logger.warn("Not resolved: ${project.path}:${configuration.name}: ${it.message}") }
            }
        }
    }
}
