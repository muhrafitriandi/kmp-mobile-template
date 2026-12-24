package com.yandey.kmplate.core.security

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.providers.jdk.JDK

internal actual val cryptographyProvider: CryptographyProvider get() = CryptographyProvider.JDK