# R8 rules for :androidApp. Add a rule only when R8 or a release crash proves it necessary, each with a one-line reason.
# A rule one module needs goes into that module's consumer-rules.pro, so it leaves with the module.
#
# Libraries ship their own rules, and these need nothing here (checked on the release build, see mapping.txt):
# - kotlinx.serialization keeps the generated serializers and Companion.serializer() of @Serializable classes (DTOs, routes).
# - Room keeps the generated AppDatabase_Impl it instantiates.
# - Koin uses the compiler plugin (no reflection); Ktor gets its engine passed in (no ServiceLoader lookup).

# Every renamed class goes into one unnamed package, so the package names (core.security, feature.articles) are gone too.
# checkProdReleaseReadableClasses fails when a class of the app keeps its name without a reason in readable-classes.txt.
-repackageclasses

# Verbose and debug logs are for development: the calls are removed, the app's own and the libraries'.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Stack traces keep their line numbers but not the file names; mapping.txt of the release brings both back (docs/RELEASE.md).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile