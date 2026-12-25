package com.yandey.kmplate

import android.os.Debug
import androidx.test.platform.app.InstrumentationRegistry
import shark.AndroidObjectInspectors
import shark.AndroidReferenceMatchers
import shark.FilteringLeakingObjectFinder
import shark.HeapAnalysisSuccess
import shark.HeapAnalyzer
import shark.OnAnalysisProgressListener
import java.io.File

/** The chain of references from something that lives on to each activity that is over, read from a heap dump: it takes seconds, so only once a test has failed. */
internal fun whatHoldsActivities(): String {
    val dump = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "leak.hprof")
    try {
        Debug.dumpHprofData(dump.absolutePath)
        val analysis = HeapAnalyzer(OnAnalysisProgressListener.NO_OP).analyze(
            heapDumpFile = dump,
            leakingObjectFinder = FilteringLeakingObjectFinder(AndroidObjectInspectors.appLeakingObjectFilters),
            referenceMatchers = AndroidReferenceMatchers.appDefaults,
            objectInspectors = AndroidObjectInspectors.appDefaults,
        )
        return if (analysis is HeapAnalysisSuccess) analysis.allLeaks.joinToString("\n") { it.leakTraces.first().toSimplePathString() } else analysis.toString()
    } finally {
        dump.delete()
    }
}