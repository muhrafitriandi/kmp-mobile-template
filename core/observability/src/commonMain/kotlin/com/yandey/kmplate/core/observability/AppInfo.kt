package com.yandey.kmplate.core.observability

/**
 * Which build is running: shown to the user (settings, support) and attached to crash reports. [version] is the
 * platform's own (Android versionName, iOS CFBundleShortVersionString), so it is never duplicated in config; [environment]
 * is the build's `dev` / `qa` / `prod`. Display only: code never branches on the environment.
 */
data class AppInfo(
    val version: String,
    val environment: String,
)