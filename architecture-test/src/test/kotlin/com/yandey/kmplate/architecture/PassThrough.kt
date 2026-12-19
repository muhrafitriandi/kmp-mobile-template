package com.yandey.kmplate.architecture

/**
 * Finds a use case that only forwards its call (ADR 0024): its `invoke` is one call on one of its dependencies, given
 * exactly `invoke`'s own parameters, in order. Anything else (a second call, a mapped result, a changed argument, a branch)
 * is logic, and the use case stays.
 */
internal object PassThrough {
    private val expressionBody = Regex("""=\s*(\w+)\s*\.\s*\w+\s*\(([^()]*)\)\s*$""")
    private val blockBody = Regex("""\{\s*return\s+(\w+)\s*\.\s*\w+\s*\(([^()]*)\)\s*}\s*$""")

    /** True when [invokeText] (the whole `invoke` declaration) forwards to a property in [dependencies] with [parameters]. */
    fun forwards(
        invokeText: String,
        dependencies: Collection<String>,
        parameters: List<String>,
    ): Boolean {
        val call = (expressionBody.find(invokeText) ?: blockBody.find(invokeText)) ?: return false
        val (receiver, arguments) = call.destructured
        return receiver in dependencies && arguments.argumentNames() == parameters
    }

    // `a, b`, `a = a` and a trailing comma all name the parameter itself; any other expression is not a plain forward.
    private fun String.argumentNames(): List<String>? = split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { argument ->
        val (name, value) = argument.split('=').map { it.trim() }.let { if (it.size == 2) it[0] to it[1] else it[0] to it[0] }
        if (name != value || !name.all { it.isLetterOrDigit() || it == '_' }) return null
        name
    }
}