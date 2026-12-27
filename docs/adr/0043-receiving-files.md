# 0043. Receiving files

- Status: Proposed
- Date: 2026-12-27
- Decided by: KMP-6601 and KMP-6602 in `docs/ROADMAP.md`

## Context and problem statement

An app that sends files (ADR 0038) mostly receives them too: an invoice, a ticket, a picture. A download is easy to get wrong: the whole file in memory, a request that times out after thirty seconds, half a file left behind, a log that copies it. And a file in the app's own folder can't be read by any other app.

## Considered options

1. **Android's `DownloadManager` and a background `URLSession`.** They go on without the app, but they share nothing: other headers, other errors, no user token on one of them, and a notification that the app can't shape.
2. **The app's own HTTP client,** writing to a file while the answer arrives.
3. **Save to the public Downloads folder at once.** Android 8 and 9 need a permission for it, and iOS has no such folder.

## Decision

Option 2.

1. **`FileDownloads.save`** (`core:network`) runs a request of either client and writes the answer to the app's cache in small pieces. It returns a `LocalFile`, the same type a picked file has. Every error is a `DataError`, a full disk included. `savePublicFile` is the same for a public file on any host.
2. **`fileDownload(onProgress)`** marks the request, as `fileBody` does for sending: no limit on the whole time, progress once per percent, and nothing in the log.
3. **The caller names the file and sets the largest size.** A server decides neither where a file goes nor how much room it takes.
4. **`CachedFiles`** (`core:common`) is the folder behind downloads and picked files. It leaves nothing of a file that didn't arrive whole, and deletes what is older than a day.
5. **`ExternalActions.openFile` and `shareFile`** (`core:platform`) hand a `LocalFile` to another app. Android gives the chosen app the right to read that one file, through a `FileProvider` that knows only the folders of downloads and picked files. iOS shows a preview or the share sheet, over a copy that has the file's own name and takes no room.

## Consequences

- Good: a data source downloads in one line, with the same client, errors and tests as every other request.
- Good: cancelling the coroutine stops it, and nothing stays.
- Bad: a download lives as long as its scope. One that must go on without the app needs a background task, and one that was interrupted starts again from the beginning.
- Good: no permission on any Android version, and no other app can read the folder.
- Bad: a file the user wants to keep has to be saved elsewhere, from the app it is opened in.