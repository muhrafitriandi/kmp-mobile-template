package com.yandey.kmplate.core.security.integrity

/** The files and libraries the root and hooking checks look for. Lists, so a new tool is one more line. */
internal object KnownTools {
    /** Parts of the names of libraries that hooking tools load into an app. */
    private val HOOKING_LIBRARIES = listOf("frida", "xposed", "lspatch", "lsposed", "substrate", "libhooker", "ellekit", "cynject", "sslkillswitch")

    /** Files a rooted Android device has: the `su` program, and what installs it. */
    val ANDROID_ROOT_FILES: List<String> =
        listOf("/system/bin/", "/system/xbin/", "/sbin/", "/su/bin/", "/data/local/", "/data/local/bin/", "/data/local/xbin/", "/vendor/bin/").map { "${it}su" } +
            listOf("/system/app/Superuser.apk", "/data/adb/magisk", "/data/adb/ksu")

    /** Files a jailbroken iPhone has. `/var/jb` is where the current, rootless jailbreaks live. */
    val IOS_JAILBREAK_FILES: List<String> = listOf(
        "/var/jb",
        "/private/var/lib/apt",
        "/Applications/Cydia.app",
        "/Applications/Sileo.app",
        "/Library/MobileSubstrate/MobileSubstrate.dylib",
        "/usr/sbin/sshd",
        "/usr/bin/ssh",
        "/etc/apt",
    )

    /** Whether one of the [loadedLibraries] (paths or memory-map lines) belongs to a hooking tool. */
    fun isHooked(loadedLibraries: Sequence<String>): Boolean = loadedLibraries.any { library -> HOOKING_LIBRARIES.any { library.contains(it, ignoreCase = true) } }
}