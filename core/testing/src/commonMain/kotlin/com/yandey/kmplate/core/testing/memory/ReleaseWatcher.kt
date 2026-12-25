package com.yandey.kmplate.core.testing.memory

import com.yandey.kmplate.core.common.memory.LeakWatch

/**
 * Remembers, without holding it, everything the app says it is done with ([LeakWatch], ADR 0036), and knows what is still
 * held. Create it before the test does anything and [close] it afterwards.
 */
class ReleaseWatcher : AutoCloseable {
    private val watched = mutableListOf<Pair<String, WeakRef>>()

    /** The class of every object announced so far. */
    val announced: List<String> get() = watched.map { it.first }

    init {
        LeakWatch.sendTo { target -> watched += target::class.simpleName.orEmpty() to WeakRef(target) }
    }

    /**
     * Collects garbage once and returns the classes of what is still held. Not empty right away is normal: an animation or
     * a frame can still be using a screen, so ask again until it is, or until a few seconds have passed.
     */
    fun stillHeld(): List<String> {
        collectGarbage()
        return watched.filterNot { it.second.isReleased }.map { it.first }
    }

    override fun close() = LeakWatch.sendTo(null)
}