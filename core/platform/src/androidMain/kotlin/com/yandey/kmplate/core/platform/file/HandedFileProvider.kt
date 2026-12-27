package com.yandey.kmplate.core.platform.file

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.platform.R
import java.io.File

/**
 * Gives another app a file of this one's cache, under the name the user knows. Its path says nothing about the type, so the
 * type comes from that name.
 */
internal class HandedFileProvider : FileProvider(R.xml.core_platform_handed_files) {
    override fun getType(uri: Uri): String? = uri.getQueryParameter(NAME)?.let(::typeOf) ?: super.getType(uri)

    private fun typeOf(name: String): String? = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', missingDelimiterValue = "").lowercase())

    companion object {
        /** Where [FileProvider] keeps the name in the address. */
        private const val NAME = "displayName"

        /** The address of [file], which only an app with a grant can read. */
        fun addressOf(context: Context, file: LocalFile): Uri = getUriForFile(context, "${context.packageName}.files", File(file.path), file.name)
    }
}