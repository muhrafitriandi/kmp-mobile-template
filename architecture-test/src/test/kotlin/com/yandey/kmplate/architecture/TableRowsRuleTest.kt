package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.string.shouldStartWith
import kotlin.test.Test

/** [TableRows] finds the tables that would grow forever, and leaves the others alone. */
class TableRowsRuleTest {
    @Test
    fun aTableWithoutAnAnswer_isFound_withOrWithoutTheAnnotation() {
        problemsOf(table(answer = "")) shouldHaveSize 1
        problemsOf(table(answer = "@RowsLiveUntil()")) shouldHaveSize 1
    }

    @Test
    fun replaced_needsTheDeleteAndTheWriteInOneTransaction() {
        val apart = listOf(DELETE_ALL, UPSERT)
        val together = apart + function("replaceAll", "@Transaction suspend fun replaceAll(rows: List<OrderEntity>) { deleteAll(); upsert(rows) }")
        val onlyDeletes = apart + function("replaceAll", "@Transaction suspend fun replaceAll() { deleteAll() }")

        problemsOf(table("REPLACED"), apart, "dao.deleteAll(); dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("REPLACED"), onlyDeletes, "dao.replaceAll(); dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("REPLACED"), together, "dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("REPLACED"), together, "dao.replaceAll(rows)").shouldBeEmpty()
    }

    @Test
    fun replaced_isTrueForATableOfOneRow() {
        problemsOf(table("REPLACED", key = "@PrimaryKey val id: Int = SINGLE_ROW_ID"), listOf(UPSERT), "dao.upsert(row)").shouldBeEmpty()
        problemsOf(table("REPLACED", key = "@PrimaryKey val id: Int, val other: Int = SINGLE_ROW_ID"), listOf(UPSERT), "dao.upsert(row)") shouldHaveSize 1
    }

    @Test
    fun aCleanupThatNobodyCalls_isFound() {
        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("SENT"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows)") shouldHaveSize 1

        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows); dao.deleteOlderThan(1)").shouldBeEmpty()
        problemsOf(table("SENT"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); ids.forEach(dao::delete)").shouldBeEmpty()
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); dao.delete(1)").shouldBeEmpty()
    }

    @Test
    fun aCallOnSomethingElse_orInAnotherDao_isNoCall() {
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); files.delete(1)") shouldHaveSize 1
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "with(dao) { upsert(rows) }") shouldHaveSize 1
    }

    @Test
    fun aCallThroughTheDatabase_counts() {
        val code = "class Store(private val database: AppDatabase) { fun f() { database.orderDao().upsert(rows) } }"

        problems(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), code) shouldHaveSize 1
        problems(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), code + "fun g() = database.orderDao().delete(1)").shouldBeEmpty()
    }

    @Test
    fun aCleanupCalledByTheFunctionThatWrites_counts() {
        val store = function("store", "@Transaction suspend fun store(rows: List<OrderEntity>) { deleteOlderThan(1); upsert(rows) }")

        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD, store), "dao.store(rows)").shouldBeEmpty()
    }

    @Test
    fun aQueryThatDoesSomethingElse_isNoCleanup() {
        val otherTable = function("deleteOlderThan", """@Query("DELETE FROM order_line WHERE at < :millis") suspend fun deleteOlderThan(millis: Long)""")

        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); dao.delete(1)") shouldHaveSize 1
        problemsOf(table("TOO_OLD"), listOf(UPSERT, otherTable), "dao.upsert(rows); dao.deleteOlderThan(1)") shouldHaveSize 1
        problemsOf(table("SENT"), listOf(UPSERT, DELETE_ALL), "dao.upsert(rows); dao.deleteAll()") shouldHaveSize 1
    }

    @Test
    fun everyAnswerIsChecked_notOnlyTheFirst() {
        val replaceAll = function("replaceAll", "@Transaction suspend fun replaceAll(rows: List<OrderEntity>) { deleteAll(); upsert(rows) }")

        problemsOf(table("REPLACED, RowEnd.TOO_OLD"), listOf(UPSERT, DELETE_ALL, replaceAll), "dao.replaceAll(rows)").single() shouldStartWith "OrderEntity: TOO_OLD"
    }

    @Test
    fun otherWaysToWriteADelete_areUnderstood() {
        val annotated = function("delete", "@Delete suspend fun delete(order: OrderEntity)")
        val quotes = List(3) { '"' }.joinToString("")
        val overLines = function("deleteOlderThan", "@Query($quotes delete from `order`\n where at < :millis $quotes) suspend fun deleteOlderThan(millis: Long)")
        val namedByItsClass = Table("OrderEntity", "@RowsLiveUntil(RowEnd.SENT) @Entity data class OrderEntity(@PrimaryKey val id: Long)")
        val fromTheClass = function("delete", """@Query("DELETE FROM OrderEntity WHERE id = :id") suspend fun delete(id: Long)""")

        problemsOf(table("SENT"), listOf(UPSERT, annotated), "dao.upsert(rows); dao.delete(order)").shouldBeEmpty()
        problemsOf(table("TOO_OLD"), listOf(UPSERT, overLines), "dao.upsert(rows); dao.deleteOlderThan(1)").shouldBeEmpty()
        problemsOf(namedByItsClass, listOf(UPSERT, fromTheClass), "dao.upsert(rows); dao.delete(1)").shouldBeEmpty()
    }

    @Test
    fun withParent_needsACascadeFromAnotherTable() {
        problemsOf(table("WITH_PARENT")) shouldHaveSize 1
        problemsOf(table("WITH_PARENT", keys = "ForeignKey(entity = CustomerEntity::class, childColumns = [COLUMN])")) shouldHaveSize 1
        // A tree: its first row has no parent.
        problemsOf(table("WITH_PARENT", keys = "ForeignKey(entity = OrderEntity::class, onDelete = ForeignKey.CASCADE)")) shouldHaveSize 1
        problemsOf(table("WITH_PARENT", keys = "ForeignKey(entity = CustomerEntity::class, onDelete = ForeignKey.CASCADE)")).shouldBeEmpty()
    }

    @Test
    fun aNewTable_needsItsQueryAtOnce_andACallerOnceAFeatureHasTheDao() {
        problems(table("TOO_OLD"), listOf(UPSERT), "") shouldHaveSize 1
        problems(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD), "fun orderDao(database: AppDatabase): OrderDao = database.orderDao()").shouldBeEmpty()
    }

    @Test
    fun anAnswerTheRuleDoesntKnow_isFound() {
        problemsOf(table("SOMETIME")) shouldHaveSize 1
    }

    /** The problems of [table] when a class that has the DAO as `dao` runs [calls]. */
    private fun problemsOf(
        table: Table,
        functions: List<DaoFunction> = emptyList(),
        calls: String = "",
    ) = problems(table, functions, "class Source(private val dao: OrderDao, private val files: Files) { fun f() { $calls } }")

    private fun problems(
        table: Table,
        functions: List<DaoFunction>,
        code: String,
    ) = TableRows(listOf(table), listOf(Dao("OrderDao", functions, otherCode = listOf(code)))).problems()

    private fun table(
        end: String = "",
        answer: String = "@RowsLiveUntil(RowEnd.$end)",
        key: String = "@PrimaryKey val id: Long",
        keys: String = "",
    ) = Table("OrderEntity", """$answer @Entity(tableName = "order", foreignKeys = [$keys]) data class OrderEntity($key)""")

    private companion object {
        fun function(name: String, code: String) = DaoFunction(name, code)

        val UPSERT = function("upsert", "@Upsert suspend fun upsert(rows: List<OrderEntity>)")
        val DELETE_ALL = function("deleteAll", """@Query("DELETE FROM `order`") suspend fun deleteAll()""")
        val DELETE_ONE = function("delete", """@Query("DELETE FROM `order` WHERE id = :id") suspend fun delete(id: Long)""")
        val DELETE_OLD = function("deleteOlderThan", """@Query("DELETE FROM `order` WHERE at < :millis") suspend fun deleteOlderThan(millis: Long)""")
    }
}