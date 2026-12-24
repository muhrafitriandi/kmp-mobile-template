package com.yandey.kmplate.core.security.integrity

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import java.io.File
import java.security.MessageDigest

@Single(binds = [IntegrityCheck::class])
internal class DeveloperOptionsCheck(@Provided private val context: Context) : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.DEVELOPER_OPTIONS.findingIf(context.isSettingOn(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED))
}

@Single(binds = [IntegrityCheck::class])
internal class UsbDebuggingCheck(@Provided private val context: Context) : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.USB_DEBUGGING.findingIf(context.isSettingOn(Settings.Global.ADB_ENABLED))
}

private fun Context.isSettingOn(name: String): Boolean = Settings.Global.getInt(contentResolver, name, 0) != 0

@Single(binds = [IntegrityCheck::class])
internal class DebuggerCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.DEBUGGER.findingIf(Debug.isDebuggerConnected() || Debug.waitingForDebugger())
}

@Single(binds = [IntegrityCheck::class])
internal class EmulatorCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? =
        IntegritySignal.EMULATOR.findingIf(Build.HARDWARE in EMULATOR_HARDWARE || Build.FINGERPRINT.startsWith("generic") || Build.PRODUCT.startsWith("sdk_"))

    private companion object {
        val EMULATOR_HARDWARE = setOf("goldfish", "ranchu", "vbox86")
    }
}

@Single(binds = [IntegrityCheck::class])
internal class RootCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.ROOTED.findingIf(Build.TAGS?.contains("test-keys") == true || KnownTools.ANDROID_ROOT_FILES.any { File(it).exists() })
}

/** The libraries mapped into this process: a hooking tool has to be one of them. */
@Single(binds = [IntegrityCheck::class])
internal class HookingCheck : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.HOOKED.findingIf(File("/proc/self/maps").useLines(block = KnownTools::isHooked))
}

@Single(binds = [IntegrityCheck::class])
internal class RepackagingCheck(
    @Provided private val context: Context,
    private val config: IntegrityConfig,
) : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.REPACKAGED.findingIf(config.signingCertificate != null && config.signingCertificate !in signingCertificates())

    /** Every certificate the app was ever signed with: after a key rotation the old one still counts. */
    private fun signingCertificates(): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return legacySigningCertificates()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
        val signers = if (info?.hasMultipleSigners() == true) info.apkContentsSigners else info?.signingCertificateHistory
        return signers.orEmpty().map { it.toByteArray().sha256() }
    }

    @Suppress("DEPRECATION", "PackageManagerGetSignatures") // the only way before API 28; every certificate is compared, not only the first
    private fun legacySigningCertificates(): List<String> =
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures.orEmpty().map { it.toByteArray().sha256() }

    private fun ByteArray.sha256(): String = MessageDigest.getInstance("SHA-256").digest(this).toHexString()
}

@Single(binds = [IntegrityCheck::class])
internal class HarmfulAppsCheck(@Provided private val context: Context) : IntegrityCheck {
    override fun find(): IntegrityFinding? {
        val names = HarmfulApps.PACKAGES.mapNotNull(::nameIfInstalled).distinct()
        return if (names.isEmpty()) null else IntegrityFinding(IntegritySignal.HARMFUL_APP, details = names)
    }

    private fun nameIfInstalled(packageName: String): String? = try {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)).toString() }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

/**
 * Apps that can tap in other apps, found by what they can do and not by name: Android lets an app do that only through an
 * accessibility service that asks for gestures. One that says it is an accessibility tool (a claim Google Play checks)
 * is left out. Before Android 12 an app can't say so, and a warning would hit the people who need such tools.
 */
@Single(binds = [IntegrityCheck::class])
internal class ScreenControlAppsCheck(@Provided private val context: Context) : IntegrityCheck {
    override fun find(): IntegrityFinding? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val names = context.getSystemService(AccessibilityManager::class.java).installedAccessibilityServiceList
            .filter { it.canTap && !it.isAccessibilityTool && !it.isFromTheSystem }
            .map { it.resolveInfo.serviceInfo.applicationInfo.loadLabel(context.packageManager).toString() }
            .distinct()
        return if (names.isEmpty()) null else IntegrityFinding(IntegritySignal.SCREEN_CONTROL_APP, details = names)
    }

    private val AccessibilityServiceInfo.canTap: Boolean get() = capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES != 0
}

@Single(binds = [IntegrityCheck::class])
internal class AccessibilityServiceCheck(@Provided private val context: Context) : IntegrityCheck {
    override fun find(): IntegrityFinding? = IntegritySignal.ACCESSIBILITY_SERVICE.findingIf(installedServices().any())

    private fun installedServices() = context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .filterNot { it.isFromTheSystem }
}

private val AccessibilityServiceInfo.isFromTheSystem: Boolean get() = resolveInfo.serviceInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0