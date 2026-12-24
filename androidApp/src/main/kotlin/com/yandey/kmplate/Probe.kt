package com.yandey.kmplate

import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import kotlin.concurrent.thread

/** Temporary: logs every frame gap of the first seconds, and what the main thread did in the long ones. */
object Probe {
    private const val TAG = "PROBE"
    private const val RUN_MS = 14_000L
    private val origin = Process.getStartElapsedRealtime()
    private val samples = ArrayList<Pair<Long, Array<StackTraceElement>>>()
    private val gaps = ArrayList<LongRange>()

    private fun now() = SystemClock.elapsedRealtime() - origin

    fun start() {
        Log.i(TAG, "activity onCreate at ${now()}")
        val main = Looper.getMainLooper().thread
        var last = now()
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val at = now()
                if (at - last > 60) synchronized(gaps) { gaps += last..at }.also { Log.i(TAG, "gap ${at - last} ms: $last..$at") }
                last = at
                if (at < RUN_MS) Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(callback)
        thread(name = "probe") {
            while (now() < RUN_MS) {
                samples += now() to main.stackTrace
                Thread.sleep(8)
            }
            report()
        }
    }

    private fun report() {
        synchronized(gaps) { gaps.toList() }.filter { it.last - it.first > 120 }.forEach { gap ->
            val inside = samples.filter { it.first in gap }
            Log.i(TAG, "== gap $gap, ${inside.size} samples")
            inside.flatMap { (_, stack) -> stack.map { "${it.className.substringAfterLast("kmplate.")}.${it.methodName}" }.distinct() }
                .groupingBy { it }.eachCount().entries
                .map { it.key to it.value * 100 / inside.size.coerceAtLeast(1) }
                .filter { (name, share) -> share in 7..97 && !name.startsWith("androidx.compose.runtime.") && !name.startsWith("java.") && !name.startsWith("android.view.ViewRoot") }
                .sortedByDescending { it.second }.take(70)
                .forEach { (name, share) -> Log.i(TAG, "  $share% $name") }
        }
        Log.i(TAG, "report done")
    }
}
