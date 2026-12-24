package com.yandey.kmplate.core.security.integrity

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cValuesOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import org.koin.core.annotation.Single
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.darwin.CTL_KERN
import platform.darwin.KERN_PROC
import platform.darwin.KERN_PROC_PID
import platform.darwin.P_TRACED
import platform.darwin.kinfo_proc
import platform.darwin.sysctl
import platform.posix.RTLD_NOW
import platform.posix.dlopen
import platform.posix.dlsym
import platform.posix.getpid
import platform.posix.size_tVar

/** The kernel's own record of this process says whether another one traces it. */
@OptIn(ExperimentalForeignApi::class)
@Single(binds = [IntegrityCheck::class])
internal class DebuggerCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.DEBUGGER.findingIf(isTraced())

    private fun isTraced(): Boolean = memScoped {
        val query = cValuesOf(CTL_KERN, KERN_PROC, KERN_PROC_PID, getpid())
        val process = alloc<kinfo_proc>()
        val size = alloc<size_tVar>().apply { value = sizeOf<kinfo_proc>().convert() }
        val answered = sysctl(query, 4u, process.ptr, size.ptr, null, 0u) == 0
        answered && process.kp_proc.p_flag and P_TRACED != 0
    }
}

@Single(binds = [IntegrityCheck::class])
internal class SimulatorCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.EMULATOR.findingIf(isSimulator())
}

/** A simulator shows the Mac's own files (`/usr/bin/ssh`), so there it says nothing. */
@Single(binds = [IntegrityCheck::class])
internal class JailbreakCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.ROOTED.findingIf(!isSimulator() && KnownTools.IOS_JAILBREAK_FILES.any(NSFileManager.defaultManager::fileExistsAtPath))
}

@Single(binds = [IntegrityCheck::class])
internal class HookingCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.HOOKED.findingIf(KnownTools.isHooked(loadedLibraries()))
}

/**
 * The path of every library in this process, from dyld's public `_dyld_image_count` and `_dyld_get_image_name`.
 * Kotlin/Native has no bindings for them, and generating some needs a Mac, so they are looked up by name.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun loadedLibraries(): Sequence<String> {
    val process = dlopen(null, RTLD_NOW)
    val count = dlsym(process, "_dyld_image_count")?.reinterpret<CFunction<() -> UInt>>()
    val nameAt = dlsym(process, "_dyld_get_image_name")?.reinterpret<CFunction<(UInt) -> CPointer<ByteVar>?>>()
    if (count == null || nameAt == null) return emptySequence()
    return (0u until count()).asSequence().mapNotNull { nameAt(it)?.toKString() }
}

private fun isSimulator(): Boolean = "SIMULATOR_DEVICE_NAME" in NSProcessInfo.processInfo.environment