# R8 rules for :androidApp. Add a rule only when R8 or a release crash proves it necessary, each with a one-line reason.
#
# None needed today (checked on the prod release build, see mapping.txt): every library ships its own consumer rules.
# - kotlinx.serialization keeps the generated serializers and Companion.serializer() of @Serializable classes (DTOs, routes).
# - Room keeps the generated AppDatabase_Impl it instantiates.
# - Koin uses the compiler plugin (no reflection); Ktor gets its engine passed in (no ServiceLoader lookup).
# Line numbers stay in stack traces; retrace them with build/outputs/mapping/release/mapping.txt.