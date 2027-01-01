package com.yandey.kmplate.architecture

/**
 * The rule behind [TableRowsTest]: does something end the life of a table's rows, and does the app run it? It works on code
 * without comments, so its own test can hand it tables that break it.
 *
 * It can't know that a cleanup runs often enough, or that its limit fits. That stays with the author and the DAO's test.
 *
 * @param queues the entities whose rows are deleted as soon as they are sent
 */
internal class TableRows(
    private val tables: List<Table>,
    private val daos: List<Dao>,
    private val queues: Set<String> = emptySet(),
) {
    /** One line for every table whose rows may stay forever, or go too early, with what to do. */
    fun problems(): List<String> = tables.flatMap { table ->
        val found = if (table.ends.isEmpty()) {
            listOf("add @RowsLiveUntil(…), without an answer the table only grows")
        } else {
            listOfNotNull(contradiction(table)) + table.ends.mapNotNull { end -> missing(table, end)?.let { "$end needs $it" } }
        }
        found.map { "${table.entity}: $it" }
    }

    private fun contradiction(table: Table): String? = when {
        REMOVED_BY_USER in table.ends && (REPLACED in table.ends || TOO_OLD in table.ends) -> "$REMOVED_BY_USER rows never go on their own, so $REPLACED and $TOO_OLD don't fit"
        SENT in table.ends && REPLACED in table.ends -> "$REPLACED would also delete the rows that aren't sent yet"
        else -> null
    }

    /** What [table] lacks to do what [end] says, or null. [children] are the tables that ask, so that a circle ends. */
    private fun missing(
        table: Table,
        end: String,
        children: Set<Table> = emptySet(),
    ): String? {
        val parents = tables.filter { it.entity in table.parents && it != table && it !in children && end in it.ends }
        return if (parents.any { missing(it, end, children + table) == null }) null else missingInDaos(table, end)
    }

    private fun missingInDaos(table: Table, end: String): String? = when (end) {
        REPLACED -> "a @Transaction function that gets the new rows, deletes the old ones and writes, and a caller".takeUnless {
            table.hasOneRow || isRun(table) { function, dao -> function.replaces(table, dao) }
        }

        TOO_OLD -> if (SENT in table.ends) {
            "a DELETE by the time a row was sent (sent_at_millis < :millis), so that one that isn't sent stays, and a caller".takeUnless { expires(table) { it.looksAtTheSending } }
        } else {
            "a DELETE that compares a time (<), and a caller: best the function that writes new rows".takeUnless { expires(table) { true } }
        }

        SENT -> missingForSent(table)

        REMOVED_BY_USER -> missingForUser(table)

        else -> "a rule in TableRows: it isn't a RowEnd this knows"
    }

    private fun expires(table: Table, condition: (DaoFunction) -> Boolean) =
        isRun(table) { function, _ -> table.isDeletedBy(function) && function.comparesATime && condition(function) }

    private fun missingForSent(table: Table): String? = when {
        TOO_OLD in table.ends || REMOVED_BY_USER in table.ends -> null
        table.entity !in queues -> "$TOO_OLD or $REMOVED_BY_USER next to it, which says when a sent row may go. A queue that empties itself is named in TableRowsTest"
        else -> "a DELETE for the rows that were sent, and a caller".takeUnless { isRun(table) { function, _ -> table.isDeletedBy(function) && function.picksRows } }
    }

    private fun missingForUser(table: Table): String? = when {
        isRun(table) { function, dao ->
            table.isDeletedBy(function) && (function.comparesATime || function.replaces(table, dao))
        } -> "that nothing else deletes its rows: a DAO replaces or expires them"

        // Called by a class that has the DAO, and not by the function that writes: somebody asks for it.
        else -> "a DELETE that is called when the user asks".takeUnless {
            isRun(table) { function, dao -> table.isDeletedBy(function) && (!dao.isUsed || function.name in dao.calls) }
        }
    }

    /**
     * Some DAO of [table] has a function that [cleansUp], and the app calls it. A caller isn't needed while no code has the
     * DAO: nothing fills a new table before its feature.
     */
    private fun isRun(table: Table, cleansUp: (DaoFunction, Dao) -> Boolean): Boolean {
        val using = daos.filter { dao -> dao.functions.any(table::isIn) }
        val isUsed = using.any { it.isUsed }
        return using.any { dao -> dao.functions.any { cleansUp(it, dao) && (!isUsed || it in dao.calledFunctions) } }
    }

    /** Gets the new rows, then deletes and writes in one transaction, itself or through functions of the same DAO. */
    private fun DaoFunction.replaces(table: Table, dao: Dao): Boolean {
        val steps = dao.reachedFrom(listOf(this))
        return "@Transaction" in code && table.isGivenTo(this) && steps.any(table::isDeletedBy) && steps.any(table::isWrittenBy)
    }

    private companion object {
        const val REPLACED = "REPLACED"
        const val TOO_OLD = "TOO_OLD"
        const val SENT = "SENT"
        const val REMOVED_BY_USER = "REMOVED_BY_USER"
    }
}

/** An `@Entity` class: its name and its [code], annotations included. */
internal data class Table(
    val entity: String,
    val code: String,
) {
    /** Room names a table after its class when the entity doesn't. */
    private val name = TABLE_NAME.find(code)?.groupValues?.get(1) ?: entity

    private val deletion = Regex("""DELETE\s+FROM\s+[`"]?$name\b""", RegexOption.IGNORE_CASE)
    private val insertion = Regex("""(INSERT|REPLACE)\b[^"]*\bINTO\s+`?$name\b""", RegexOption.IGNORE_CASE)
    private val mention = Regex("""\b($entity|$name)\b""")
    private val entityType = Regex("""\b$entity\b""")

    /** The answers of `@RowsLiveUntil`. */
    val ends: List<String> = ANSWERS.find(code)?.let { ANSWER.findAll(it.groupValues[1]) }.orEmpty().map { it.value }.toList()

    /** The entities whose deleted rows take this table's rows along. */
    val parents: List<String> = code.split(FOREIGN_KEY).drop(1).filter { CASCADE.containsMatchIn(it) }.mapNotNull { PARENT.find(it)?.groupValues?.get(1) }

    /** Its key is a constant, so a write can only replace the row. */
    val hasOneRow: Boolean = ONE_ROW.containsMatchIn(code)

    fun isGivenTo(function: DaoFunction): Boolean = entityType.containsMatchIn(function.code)

    fun isIn(function: DaoFunction): Boolean = mention.containsMatchIn(function.code)

    fun isDeletedBy(function: DaoFunction): Boolean = deletion.containsMatchIn(function.code) || ("@Delete" in function.code && entityType.containsMatchIn(function.code))

    fun isWrittenBy(function: DaoFunction): Boolean =
        insertion.containsMatchIn(function.code) || (WRITES.containsMatchIn(function.code) && entityType.containsMatchIn(function.code))

    private companion object {
        val ANSWERS = Regex("""@RowsLiveUntil\(([^)]*)\)""")
        val ANSWER = Regex("""\b[A-Z][A-Z_]+\b""")
        val TABLE_NAME = Regex("""tableName\s*=\s*"(\w+)"""")
        val FOREIGN_KEY = Regex("""\bForeignKey\(""")
        val CASCADE = Regex("""onDelete\s*=\s*(ForeignKey\.)?CASCADE\b""")
        val PARENT = Regex("""\bentity\s*=\s*(\w+)::class""")
        val ONE_ROW = Regex("""@PrimaryKey\s+val\s+\w+:\s*\w+\s*=\s*SINGLE_ROW_ID\b""")
        val WRITES = Regex("""@(Insert|Upsert)\b""")
    }
}

/** A function of a DAO: its [code] has the annotations and the body. */
internal data class DaoFunction(
    val name: String,
    val code: String,
) {
    val comparesATime: Boolean get() = "<" in condition
    val looksAtTheSending: Boolean get() = SENDING.containsMatchIn(condition)
    val picksRows: Boolean get() = "@Delete" in code || condition.isNotBlank()

    /** What follows `WHERE` in its SQL. */
    private val condition get() = CONDITION.find(code)?.groupValues?.get(1).orEmpty()

    private companion object {
        val SENDING = Regex("""\b(sent|submitted|synced)""", RegexOption.IGNORE_CASE)
        val CONDITION = Regex("""\bWHERE\b([^"]*)"""", RegexOption.IGNORE_CASE)
    }
}

/** A `@Dao` type: its [functions], and the code of every file outside it ([otherCode]). */
internal data class Dao(
    val name: String,
    val functions: List<DaoFunction>,
    val otherCode: List<String>,
) {
    /** `dao: OrderDao` gives `dao`; `orderDao()` is the database's own function. */
    private val holder = Regex("""\b(\w+)\s*:\s*$name\b""")
    private val fromDatabase = Regex.escape("${name.replaceFirstChar(Char::lowercase)}()")

    /** The names of the functions called from outside. */
    val calls: List<String> = otherCode.flatMap { code ->
        val receivers = holder.findAll(code).map { it.groupValues[1] }.toSet() + fromDatabase
        Regex("""\b(?:${receivers.joinToString("|")})\s*(?:\.|::)\s*(\w+)""").findAll(code).map { it.groupValues[1] }
    }

    /** Some code outside has the DAO. Whether it calls anything is the question, so this alone makes a cleanup necessary. */
    val isUsed: Boolean = calls.isNotEmpty() || otherCode.any { holder.containsMatchIn(it) }

    /** What the app runs: the functions called from outside, and the ones those call. */
    val calledFunctions: Set<DaoFunction> = reachedFrom(functions.filter { it.name in calls })

    fun reachedFrom(start: List<DaoFunction>): Set<DaoFunction> {
        val reached = start.toMutableSet()
        val open = ArrayDeque(start)
        while (open.isNotEmpty()) {
            val caller = open.removeFirst()
            functions.filter { it.name != caller.name && Regex("""\b${it.name}\(""").containsMatchIn(caller.code) }.forEach { if (reached.add(it)) open.addLast(it) }
        }
        return reached
    }
}