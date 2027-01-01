package com.yandey.kmplate.core.unlock

import io.kotest.matchers.shouldBe
import platform.Foundation.NSError
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorAuthenticationFailed
import platform.LocalAuthentication.LAErrorBiometryLockout
import platform.LocalAuthentication.LAErrorBiometryNotAvailable
import platform.LocalAuthentication.LAErrorBiometryNotEnrolled
import platform.LocalAuthentication.LAErrorDomain
import platform.LocalAuthentication.LAErrorNotInteractive
import platform.LocalAuthentication.LAErrorPasscodeNotSet
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import kotlin.test.Test

class UnlockResultTest {
    private fun refused(code: Long) = unlockResult(isOwner = false, NSError.errorWithDomain(LAErrorDomain, code, userInfo = null))

    @Test
    fun onlyTheOwner_unlocks() {
        unlockResult(isOwner = true, error = null) shouldBe UnlockResult.UNLOCKED
        unlockResult(isOwner = false, error = null) shouldBe UnlockResult.REFUSED
    }

    @Test
    fun aNoOfTheUser_orLeavingTheApp_isNoFailure() {
        listOf(LAErrorUserCancel, LAErrorSystemCancel, LAErrorAppCancel, LAErrorAuthenticationFailed).forEach { refused(it) shouldBe UnlockResult.REFUSED }
    }

    @Test
    fun aCheckThatCouldntRun_isToldApart() {
        listOf(LAErrorBiometryNotAvailable, LAErrorBiometryLockout, LAErrorNotInteractive).forEach { refused(it) shouldBe UnlockResult.UNAVAILABLE }
    }

    @Test
    fun whatThePhoneMisses_isToldApart() {
        refused(LAErrorPasscodeNotSet) shouldBe UnlockResult.NO_SCREEN_LOCK
        refused(LAErrorBiometryNotEnrolled) shouldBe UnlockResult.NO_BIOMETRICS
    }

    /** A simulator has no enrolled face or finger. The question itself belongs to the system, so a person checks it on a phone. */
    @Test
    fun withoutAnEnrolledFace_onlyBiometricsArentOffered() {
        SystemUnlock(UnlockPolicy.BIOMETRIC_ONLY, onResult = {}).isReady() shouldBe false
    }
}