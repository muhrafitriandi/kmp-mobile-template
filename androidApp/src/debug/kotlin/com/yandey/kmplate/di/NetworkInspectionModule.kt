package com.yandey.kmplate.di

import android.content.Context
import com.chuckerteam.chucker.api.ChuckerInterceptor
import okhttp3.Interceptor
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/**
 * Debug builds: Chucker records every call but the images and shows it from a notification (ADR 0006). Its interceptor is collected by
 * `httpClientEngine` in `core:network` androidMain. Release builds get the empty module of the same name instead.
 */
@Module
class NetworkInspectionModule {
    @Single
    fun chucker(@Provided context: Context): Interceptor = SkipImages(ChuckerInterceptor.Builder(context).redactHeaders(*REDACTED_HEADERS).build())

    private companion object {
        /** The headers `core:network` hides in its HTTP log (`sanitizeHeader`), plus cookies. Keep the two lists in step. */
        val REDACTED_HEADERS = arrayOf("Authorization", "X-Client-Id", "Cookie", "Set-Cookie")
    }
}