package com.yandey.kmplate.convention.model

/** Finds the app's own classes that a release build left with their name, from R8's mapping file. */
object ReadableClasses {
    /**
     * The classes under [appPackage] that [mapping] maps to themselves and [allowed] doesn't name. An [allowed] line is a
     * class, or the start of one followed by `*`; what follows a `#` is the reason.
     */
    fun find(
        mapping: Sequence<String>,
        appPackage: String,
        allowed: List<String>,
    ): List<String> {
        val patterns = allowed.map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }
        return mapping
            .mapNotNull { CLASS_LINE.matchEntire(it) }
            .filter { it.groupValues[1] == it.groupValues[2] }
            .map { it.groupValues[1] }
            .filter { it.startsWith("$appPackage.") }
            .filterNot { name -> patterns.any { if (it.endsWith("*")) name.startsWith(it.dropLast(1)) else name == it } }
            .toList()
    }

    /** `com.example.Article -> a.b:`. A class's members are indented, and comments start with `#`. */
    private val CLASS_LINE = Regex("""(\S+) -> (\S+):""")
}