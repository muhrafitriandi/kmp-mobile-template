package com.yandey.kmplate.core.database

/**
 * How the rows of a table go away. Every `@Entity` says it, and the architecture test checks that the app does it
 * (kmp-data-layer, "How rows go away"): a table that only grows is found when it is written, not when the phone is full.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class RowsLiveUntil(
    /** One answer, or one for each kind of row. */
    vararg val ends: RowEnd,
)

/**
 * What ends a row's life. Removing the user's data empties every table on top of it (ADR 0042). The rows of a child table
 * end with their parent's, by a foreign key with `CASCADE`: it says the same as the parent.
 */
enum class RowEnd {
    /** The next load or run replaces it, in one transaction and with the new rows at hand: a cached list, or a table of one row. */
    REPLACED,

    /** It is deleted once it is older than a limit that the owner of the data chose, best whenever newer rows are written. */
    TOO_OLD,

    /**
     * The server needs it first. Being sent alone deletes nothing: a second answer, [TOO_OLD] or [REMOVED_BY_USER], says when a
     * sent row may go, and a row that isn't sent never expires.
     */
    SENT,

    /** The user deletes it, and nothing else does. The table is as large as they make it. */
    REMOVED_BY_USER,
}