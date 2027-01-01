package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.string.shouldStartWith
import kotlin.test.Test

/** [TableRows] finds the tables that would grow forever or lose rows too early, and leaves the others alone. */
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
    fun replaced_needsTheNewRows_beforeItDeletes() {
        val loads = function("reload", "@Transaction suspend fun reload(load: suspend () -> Unit) { deleteAll(); load(); upsert(emptyList()) }")

        problemsOf(table("REPLACED"), listOf(DELETE_ALL, UPSERT, loads), "dao.reload { }") shouldHaveSize 1
    }

    @Test
    fun aCleanupThatNobodyCalls_isFound() {
        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows)") shouldHaveSize 1
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows)") shouldHaveSize 1

        problemsOf(table("TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows); dao.deleteOlderThan(1)").shouldBeEmpty()
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); ids.forEach(dao::delete)").shouldBeEmpty()
    }

    @Test
    fun sent_isNoReasonToDelete_theOwnerSaysWhenARowMayGo() {
        val deleteSent = function("deleteSentBefore", """@Query("DELETE FROM `order` WHERE sent_at_millis < :millis") suspend fun deleteSentBefore(millis: Long)""")

        problemsOf(table("SENT"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); dao.delete(1)") shouldHaveSize 1
        problemsOf(table("SENT, RowEnd.REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); dao.delete(1)").shouldBeEmpty()
        problemsOf(table("SENT, RowEnd.TOO_OLD"), listOf(UPSERT, deleteSent), "dao.upsert(rows); dao.deleteSentBefore(1)").shouldBeEmpty()
    }

    @Test
    fun aRowThatIsntSentYet_neverExpires_andIsNeverReplaced() {
        val replaceAll = function("replaceAll", "@Transaction suspend fun replaceAll(rows: List<OrderEntity>) { deleteAll(); upsert(rows) }")

        problemsOf(table("SENT, RowEnd.TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows); dao.deleteOlderThan(1)").single() shouldStartWith "OrderEntity: TOO_OLD"
        problemsOf(table("SENT, RowEnd.REPLACED"), listOf(UPSERT, DELETE_ALL, replaceAll), "dao.replaceAll(rows)").first() shouldStartWith "OrderEntity: REPLACED"
    }

    @Test
    fun aQueueNamedAsOne_mayEmptyItself_andHasTo() {
        val problems = { functions: List<DaoFunction>, calls: String ->
            TableRows(listOf(table("SENT")), listOf(Dao("OrderDao", functions, listOf(holder(calls)))), queues = setOf("OrderEntity")).problems()
        }

        problems(listOf(UPSERT, DELETE_ONE), "dao.upsert(rows); dao.delete(1)").shouldBeEmpty()
        problems(listOf(UPSERT, DELETE_ONE), "dao.upsert(rows)") shouldHaveSize 1
        problems(listOf(UPSERT, DELETE_ALL), "dao.upsert(rows); dao.deleteAll()") shouldHaveSize 1
    }

    @Test
    fun whatTheUserKeeps_isDeletedByNothingElse() {
        val store = function("store", "@Transaction suspend fun store(rows: List<OrderEntity>) { deleteOlderThan(1); upsert(rows) }")
        val writeDeletes = function("save", "suspend fun save(rows: List<OrderEntity>) { delete(1); upsert(rows) }")

        problemsOf(table("REMOVED_BY_USER, RowEnd.TOO_OLD"), listOf(UPSERT, DELETE_OLD), "dao.upsert(rows); dao.deleteOlderThan(1)").first() shouldStartWith
            "OrderEntity: REMOVED_BY_USER rows never go on their own"
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE, DELETE_OLD, store), "dao.store(rows); dao.delete(1)") shouldHaveSize 1
        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, DELETE_ONE, writeDeletes), "dao.save(rows)") shouldHaveSize 1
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
        val namedByItsClass = Table("OrderEntity", "@RowsLiveUntil(RowEnd.REMOVED_BY_USER) @Entity data class OrderEntity(@PrimaryKey val id: Long)")
        val fromTheClass = function("delete", """@Query("DELETE FROM OrderEntity WHERE id = :id") suspend fun delete(id: Long)""")

        problemsOf(table("REMOVED_BY_USER"), listOf(UPSERT, annotated), "dao.upsert(rows); dao.delete(order)").shouldBeEmpty()
        problemsOf(table("TOO_OLD"), listOf(UPSERT, overLines), "dao.upsert(rows); dao.deleteOlderThan(1)").shouldBeEmpty()
        problemsOf(namedByItsClass, listOf(UPSERT, fromTheClass), "dao.upsert(rows); dao.delete(1)").shouldBeEmpty()
    }

    @Test
    fun aChildTable_endsWithItsParent_byACascade() {
        val cascade = "ForeignKey(entity = CustomerEntity::class, onDelete = ForeignKey.CASCADE)"
        val noCascade = "ForeignKey(entity = CustomerEntity::class, parentColumns = [COLUMN])"
        val dao = Dao("OrderDao", listOf(UPSERT, DELETE_CUSTOMER), otherCode = listOf(holder("dao.upsert(rows); dao.deleteCustomer(1)")))
        val problems = { child: Table, end: String -> TableRows(listOf(child, customer(end)), listOf(dao)).problems() }

        problems(table("REMOVED_BY_USER", keys = cascade), "REMOVED_BY_USER").shouldBeEmpty()
        problems(table("REMOVED_BY_USER", keys = noCascade), "REMOVED_BY_USER") shouldHaveSize 1
        problems(table("TOO_OLD", keys = cascade), "REMOVED_BY_USER") shouldHaveSize 1
    }

    @Test
    fun aCascadeThatOnlyLeadsBack_endsNothing() {
        val toCustomer = table("TOO_OLD", keys = "ForeignKey(entity = CustomerEntity::class, onDelete = ForeignKey.CASCADE)")
        val toItself = table("TOO_OLD", keys = "ForeignKey(entity = OrderEntity::class, onDelete = ForeignKey.CASCADE)")
        val back = customer("TOO_OLD", keys = "ForeignKey(entity = OrderEntity::class, onDelete = ForeignKey.CASCADE)")

        TableRows(listOf(toCustomer, back), emptyList()).problems() shouldHaveSize 2
        TableRows(listOf(toItself), emptyList()).problems() shouldHaveSize 1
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
    ) = problems(table, functions, holder(calls))

    private fun holder(calls: String) = "class Source(private val dao: OrderDao, private val files: Files) { fun f() { $calls } }"

    private fun customer(end: String, keys: String = "") =
        Table("CustomerEntity", """@RowsLiveUntil(RowEnd.$end) @Entity(tableName = "customer", foreignKeys = [$keys]) data class CustomerEntity(@PrimaryKey val id: Long)""")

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
        val DELETE_CUSTOMER = function("deleteCustomer", """@Query("DELETE FROM customer WHERE id = :id") suspend fun deleteCustomer(id: Long)""")
        val DELETE_OLD = function("deleteOlderThan", """@Query("DELETE FROM `order` WHERE at < :millis") suspend fun deleteOlderThan(millis: Long)""")
    }
}