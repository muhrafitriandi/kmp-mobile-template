package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class NotificationActionTest {
    private val read = NotificationAction.Run("Read", handler = "articles.read", argument = "7")
    private val article = AppNotification(
        "article-7",
        "Starship",
        "Read it now",
        NotificationTopic("articles", "Articles"),
        link = "app://articles/7",
        actions = listOf(NotificationAction.Open("All", "app://articles"), read, read.copy(label = "Delete", needsUnlock = true)),
    )

    private class Recording(override val id: String) : NotificationActionHandler {
        val runs = mutableListOf<Pair<AppNotification, String>>()

        override suspend fun run(notification: AppNotification, argument: String) {
            runs += notification to argument
        }
    }

    @Test
    fun aButton_runsTheHandlerItNames() = runTest {
        val handlers = listOf(Recording("articles.read"), Recording("articles.delete"))

        NotificationActions(handlers).run(TappedAction(article, read))

        handlers.first().runs shouldBe listOf(article to "7")
        handlers.last().runs.shouldBeEmpty()
    }

    @Test
    fun aHandlerThatIsGone_isReported() = runTest {
        unexpectedFailuresDuring { NotificationActions(emptyList()).run(TappedAction(article, read)) } shouldHaveSize 1
    }

    @Test
    fun twoHandlersWithOneId_areABug() {
        shouldThrow<IllegalArgumentException> { NotificationActions(listOf(Recording("articles.read"), Recording("articles.read"))) }
    }

    @Test
    fun moreThanThreeButtons_areABug() {
        shouldThrow<IllegalArgumentException> { article.copy(actions = List(4) { read }) }
    }

    @Test
    fun whatTheSystemKeeps_comesBackAsItWas() {
        val serializer = TappedAction.serializer()

        serializer.restore(serializer.store(TappedAction(article, read))) shouldBe TappedAction(article, read)
    }

    @Test
    fun whatCantBeRead_isReported_withoutItsTexts() = runTest {
        val failures = unexpectedFailuresDuring { AppNotification.serializer().restore("""{"title":"Call Ada"}""").shouldBeNull() }

        failures.single().stackTraceToString() shouldNotContain "Call Ada"
    }
}