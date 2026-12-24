# 0030. Encrypted data on the device: one cipher, `cryptography-kotlin`, columns instead of a whole database

- Status: Proposed
- Date: 2026-12-23
- Decided by: Phase 51 in `docs/ROADMAP.md` (KMP-5101, owner-approved 2026-12-23)
- Builds on: [ADR 0026](0026-one-database-by-default.md) (one database), [ADR 0029](0029-reporting-unexpected-failures.md) (what a lost key reports)

## Context and problem statement

Tokens are in `SecureStore`. Everything else is a plain file: a DataStore file is readable JSON, and the Room database opens in any SQLite browser. Both systems keep these files inside the app's sandbox and encrypt the disk. That is enough for most data. It isn't when the data is personal and the device is rooted, jailbroken or copied while it is unlocked.

We need one way to encrypt such data, shared by both platforms, that doesn't make a template user a cryptographer.

## Considered options

For the encryption:
1. **Android Keystore and the iOS Security framework directly.** No library. But Kotlin/Native has no AES-GCM: CryptoKit is Swift only, and CommonCrypto offers only CBC, to which we would have to add our own authentication. Two implementations of a hard thing, and only one testable without a device.
2. **`cryptography-kotlin`** (`dev.whyoleg.cryptography`), a common API over the platform's own cryptography: the JDK providers on Android, CryptoKit on iOS. No cryptography of its own.
3. **Google Tink.** No Kotlin Multiplatform artifact.

For the database:

4. **SQLCipher for the whole file.** The drivers of `androidx.sqlite` don't encrypt, and Zetetic publishes no Kotlin/Native artifact. We would build and maintain a native library and a driver.
5. **Sealite** (`io.github.pasichdev:sealite`), a ready-made SQLCipher driver for Room on both platforms. It does what we want on paper. It is two months old, has one maintainer and hardly any users, and ships prebuilt native cryptography that would open every query of every app.
6. **Encrypt the sensitive columns** with the cipher the files use.

## Decision

Options 2 and 6.

1. **`DataCipher`** (`core:common/security`) encrypts and decrypts bytes; `core:security` binds it. AES-256-GCM, a random nonce per call. The caller names where the data belongs (a file name, `table.column`), which is authenticated, so encrypted data can't be swapped between places.
2. **One key, made on first use,** kept in a `SecureStore` of its own (`DataKeyStore`), so `SecureStore.clear()` on sign-out doesn't destroy it. On Android it is encrypted by a key inside the Keystore. On iOS it is a Keychain item for this device only.
3. **"Lost" and "not now" are different failures.** `NOT_FOUND`: the key is gone or the data was changed, and nothing brings it back. Anything else, such as an iPhone that hasn't been unlocked since its restart, must not lead to a reset or a new key.
4. **`cryptography-kotlin` is used only inside `core:security`,** with the provider named in code: no lookup by reflection, nothing for R8 to break.
5. **No whole-database encryption in the template.** Encrypt the columns that need it. Revisit when `androidx.sqlite` or Zetetic publishes a driver for both platforms, or Sealite has a track record. `DatabaseFactory` is the one place a driver is set.

## Consequences

- Good: one implementation, tested on the host with real encryption, for files and columns.
- Good: no native library of ours, and no cryptography written here.
- Bad: an encrypted column can't be searched, sorted, indexed or joined. Table names, row counts and the other columns stay readable.
- Bad: the key is in the app's memory while it runs. Someone who controls the running process can read it, as with any encryption the app does itself.
- Bad: when the key is lost (a restore onto another device), the encrypted data is lost with it. Encrypt what can be downloaded again, or typed in again.
- Neutral: a new library to update. It is confined to three files.
