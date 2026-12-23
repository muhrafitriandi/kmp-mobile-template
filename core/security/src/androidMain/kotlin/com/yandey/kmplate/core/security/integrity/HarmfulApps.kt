package com.yandey.kmplate.core.security.integrity

/**
 * Apps whose purpose is to get root or to change other apps. The template's list is short and only a start: many of these
 * tools can hide under another name, and an owner with real losses adds what their own reports show.
 *
 * Android tells an app only about the packages it names, so the manifest of this module repeats the list in `<queries>`
 * (`HarmfulAppsTest` keeps the two equal). Never ask for `QUERY_ALL_PACKAGES`: Google Play allows it to few apps.
 */
internal object HarmfulApps {
    val PACKAGES: List<String> = listOf(
        "com.topjohnwu.magisk", // Magisk: root
        "me.weishu.kernelsu", // KernelSU: root
        "me.bmax.apatch", // APatch: root
        "eu.chainfire.supersu", // SuperSU: root
        "de.robv.android.xposed.installer", // Xposed: changes running apps
        "org.lsposed.manager", // LSPosed: changes running apps
        "org.meowcat.edxposed.manager", // EdXposed: changes running apps
        "com.chelpus.lackypatch", // Lucky Patcher: changes installed apps
        "com.dimonvideo.luckypatcher", // Lucky Patcher: changes installed apps
    )
}