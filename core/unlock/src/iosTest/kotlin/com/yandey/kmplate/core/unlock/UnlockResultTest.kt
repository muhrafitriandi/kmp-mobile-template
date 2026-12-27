package com.yandey.kmplate.core.unlock

import io.kotest.matchers.shouldBe
import platform.Foundation.NSError
import platform.LocalAuthentication.LAErrorDomain
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAErrorUserCancel
import kotlin.test.Test

class UnlockResultTest {
    private fun refused(code: Long) = unlockResult(isOwner = false, NSError.errorWithDomain(LAErrorDomain, code, userInfo = null))

    @Test
    fun onlyTheOwner_unlocks() {
        unlockResult(isOwner = true, error = null) shouldBe UnlockResult.UNLOCKED
        unlockResult(isOwner = false, error = null) shouldBe UnlockResult.REFUSED
        refused(LAErrorUserCancel) shouldBe UnlockResult.REFUSED
    }

    @Test
    fun aPhoneWithoutPasscode_isToldApart() {
        refused(LAErrorPasscodeNotSet) shouldBe UnlockResult.NO_SCREEN_LOCK
    }
}