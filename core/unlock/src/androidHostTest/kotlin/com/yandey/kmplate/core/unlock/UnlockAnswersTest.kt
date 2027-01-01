package com.yandey.kmplate.core.unlock

import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class UnlockAnswersTest {
    @Test
    fun onlyNoError_unlocks() {
        unlockResult(errorCode = null) shouldBe UnlockResult.UNLOCKED
    }

    @Test
    fun aNoOfTheUser_orLeavingTheApp_isNoFailure() {
        unlockResult(BiometricPrompt.ERROR_USER_CANCELED) shouldBe UnlockResult.REFUSED
        unlockResult(BiometricPrompt.ERROR_CANCELED) shouldBe UnlockResult.REFUSED
    }

    @Test
    fun whatThePhoneMisses_isToldApart() {
        unlockResult(BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL) shouldBe UnlockResult.NO_SCREEN_LOCK
        unlockResult(BiometricPrompt.ERROR_NO_BIOMETRICS) shouldBe UnlockResult.NO_BIOMETRICS
    }

    @Test
    fun onlyBiometrics_areOfferedOnlyWhenThePhoneIsSure() {
        biometricObstacle(BiometricManager.BIOMETRIC_SUCCESS) shouldBe null
        biometricObstacle(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) shouldBe UnlockResult.NO_BIOMETRICS
        biometricObstacle(BiometricManager.BIOMETRIC_STATUS_UNKNOWN) shouldBe UnlockResult.NO_BIOMETRICS
        listOf(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE, BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE, BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED, 999)
            .map(::biometricObstacle).distinct() shouldBe listOf(UnlockResult.UNAVAILABLE)
    }

    @Test
    fun aCheckThatCouldntRun_isToldApart_alsoWithACodeOfALaterAndroid() {
        val codes = listOf(BiometricPrompt.ERROR_HW_UNAVAILABLE, BiometricPrompt.ERROR_TIMEOUT, BiometricPrompt.ERROR_LOCKOUT, BiometricPrompt.ERROR_VENDOR, 999)

        codes.map(::unlockResult).distinct() shouldBe listOf(UnlockResult.UNAVAILABLE)
    }

    /** Android 9 and 10 refuse class 3 together with the passcode. */
    @Test
    fun theStrongestClass_isAskedFor_fromAndroid11() {
        listOf(26, 28, 29).forEach { minStrengthWithScreenLock(it) shouldBe Strength.Class2 }
        listOf(30, 37).forEach { (minStrengthWithScreenLock(it) is Strength.Class3) shouldBe true }
    }
}