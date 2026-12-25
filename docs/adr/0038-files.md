# 0038. Picking and sending files

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-6201 and KMP-6202 in `docs/ROADMAP.md`

## Context and problem statement

The design system shows a file and its upload, but nothing in the template could pick a file or send one. The platforms describe a picked file differently (a `content://` address on Android, a temporary file on iOS), and both take the access away again: Android when the process ends, iOS when a callback returns.

## Considered options

1. **FileKit**, a KMP library for picking files. It also covers saving, cameras and desktop, which this app has no use for, and its file type would appear in every layer.
2. **Own code on the system pickers:** about 150 lines, no new library.
3. **Ask for storage permission and read the user's files.** More access than needed, and a prompt that users refuse.

## Decision

Option 2.

1. **`rememberFilePicker`** (`core:platform`) opens the system's picker for a photo or a document. It runs outside the app, so there is no permission and no text in `Info.plist`. It is a composable, because only then does Android deliver the choice after it ended the app behind the picker. An Entry opens it from an effect and sends the choice on as an event.
2. **`PickedFiles.keep`** copies the choice into the app's cache, in small pieces, and refuses a file over the caller's limit without reading it to the end. A ViewModel gets it by injection, and tests use `FakePickedFiles`.
3. **`LocalFile`** (`core:common`) is that copy: a path, a name, a type and a size. All layers can use it, because nothing of a platform is in it.
4. **`fileBody`** (`core:network`, KMP-6202) sends a `LocalFile` as one part of a form, straight from the disk, with progress. Cancelling the coroutine cancels the upload.

Copies are deleted a day later, when the next file is picked, or by the system when space runs out.

## Consequences

- Good: a picked file stays readable for a retry, and the domain and data layers see a plain value.
- Good: no permission, no new library.
- Bad: the file is on the device twice for a while.
- Bad: an upload lives as long as its screen or scope. One that must survive the app's end needs a background task and a copy outside the cache.
- Bad: a photo keeps what the camera wrote into it, such as the place. A server that shows photos to others has to remove it.