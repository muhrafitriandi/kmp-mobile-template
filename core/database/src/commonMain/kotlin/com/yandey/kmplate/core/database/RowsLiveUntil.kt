package com.yandey.kmplate.core.database

/**
 * How the rows of a table go away. Every `@Entity` says it, and the architecture test checks that a DAO has the query for it
 * and that the app calls it (kmp-data-layer, "How rows go away"): a table that only grows is found when it is written, not
 * when the phone is full.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class RowsLiveUntil(
    /** One answer, or one for each kind of row. */
    vararg val ends: RowEnd,
)

/** What ends a row's life. Removing the user's data empties every table on top of it (ADR 0042). */
enum class RowEnd {
    /** The next load or run replaces it, in one transaction: a cached list, or a table of one row. */
    REPLACED,

    /** It is deleted once it is older than a limit, best whenever newer rows are written. */
    TOO_OLD,

    /** The server has it. It never expires: the user would lose what they did. */
    SENT,

    /** The user deletes it. The table is as large as they make it. */
    REMOVED_BY_USER,

    /** It belongs to a row of another table and is deleted with it, by a foreign key with `onDelete = CASCADE`: the lines of an order. */
    WITH_PARENT,
}