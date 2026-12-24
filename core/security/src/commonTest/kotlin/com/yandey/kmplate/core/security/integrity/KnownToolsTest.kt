package com.yandey.kmplate.core.security.integrity

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class KnownToolsTest {
    @Test
    fun aHookingToolsLibrary_isFound_inAPathOrAMemoryMapLine() {
        listOf(
            "7f1c000000-7f1c021000 r-xp 00000000 fd:00 1234  /data/local/tmp/re.frida.server/frida-agent-64.so",
            "/Library/MobileSubstrate/MobileSubstrate.dylib",
            "/data/app/org.lsposed/LSPosed.so",
            "/var/jb/usr/lib/libellekit.dylib",
        ).forEach { withClue(it) { KnownTools.isHooked(sequenceOf("/system/lib64/libc.so", it)) shouldBe true } }
    }

    @Test
    fun theSystemsAndTheAppsOwnLibraries_areNot() {
        KnownTools.isHooked(sequenceOf("/system/lib64/libc.so", "/usr/lib/libobjc.A.dylib", "[anon:dalvik-main space]", "")) shouldBe false
        KnownTools.isHooked(emptySequence()) shouldBe false
    }
}