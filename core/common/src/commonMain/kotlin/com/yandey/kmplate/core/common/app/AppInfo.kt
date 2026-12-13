package com.yandey.kmplate.core.common.app

/**
 * Which build is running: shown to the user (settings, support), attached to crash reports and sent in the
 * `X-Device-Info` header. [version] is the platform's own (Android versionName, iOS CFBundleShortVersionString), so it is
 * never duplicated in config; [environment] is the build's `dev` / `qa` / `prod`. Display only: code never branches on
 * the environment. Bound once, in `core:observability` (androidMain / iosMain): the only place the version is read.
 *
 * @property version The app's version name, e.g. "1.4.0".
 * @property environment The build's environment: `dev`, `qa` or `prod`.
 */
public data class AppInfo(
    val version: String,
    val environment: String,
)