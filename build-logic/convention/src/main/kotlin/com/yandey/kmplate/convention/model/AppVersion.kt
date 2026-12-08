package com.yandey.kmplate.convention.model

/**
 * The version name (`major.minor.patch`, bumped by release-please) is the only version number anyone edits. The Android
 * `versionCode` and the iOS build number are derived from it, so a release can never ship with a stale or reused code.
 */
object AppVersion {
    private const val MAJOR_FACTOR = 1_000_000
    private const val MINOR_FACTOR = 1_000

    /** Minor and patch must stay below this, or two versions would share a code. */
    private const val PART_LIMIT = 1_000

    /** Google Play's maximum `versionCode`. */
    private const val MAX_CODE = 2_100_000_000

    private val SEMVER = Regex("""(\d+)\.(\d+)\.(\d+)""")

    /** `1.2.3` → `1002003`. Grows with every release, and is the same number on both platforms. */
    fun code(versionName: String): Int {
        val parts = SEMVER.matchEntire(versionName)?.destructured?.toList()?.map(String::toLong)
        requireNotNull(parts) { "project-version-name \"$versionName\" must be major.minor.patch (release-please keeps it that way)" }
        val (major, minor, patch) = parts
        require(minor < PART_LIMIT && patch < PART_LIMIT) { "Minor and patch of \"$versionName\" must be below $PART_LIMIT" }
        val code = major * MAJOR_FACTOR + minor * MINOR_FACTOR + patch
        require(code in 1..MAX_CODE) { "\"$versionName\" gives version code $code, outside 1..$MAX_CODE" }
        return code.toInt()
    }
}