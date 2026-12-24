package com.yandey.kmplate.core.security

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.providers.cryptokit.CryptoKit

internal actual val cryptographyProvider: CryptographyProvider get() = CryptographyProvider.CryptoKit