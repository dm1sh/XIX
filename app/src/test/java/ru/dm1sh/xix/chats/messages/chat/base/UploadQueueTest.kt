package ru.dm1sh.xix.chats.messages.chat.base

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadQueueTest {

    private val retries = arrayListOf<() -> Unit>()
    private val queue = UploadQueue { retries.add(it) }
    private val events = arrayListOf<String>()

    /**
     * callbacks of the started attempts by upload name
     */
    private val successes = hashMapOf<String, (String) -> Unit>()
    private val errors = hashMapOf<String, (String) -> Unit>()

    private fun enqueue(name: String) {
        queue.enqueue<String>({ onSuccess, onError ->
            events.add("start $name")
            successes[name] = onSuccess
            errors[name] = onError
        }, { events.add("uploaded $it") }, { events.add("failed $name: $it") })
    }

    private fun retry() = retries.removeAt(0).invoke()

    @Test fun uploadsRunOneByOne() {
        enqueue("a")
        enqueue("b")
        enqueue("c")
        assertEquals(listOf("start a"), events)

        successes.getValue("a")("a")
        assertEquals(listOf("start a", "uploaded a", "start b"), events)

        successes.getValue("b")("b")
        successes.getValue("c")("c")
        assertEquals(listOf("start a", "uploaded a", "start b", "uploaded b", "start c", "uploaded c"), events)
    }

    @Test fun queueIsReusableWhenDrained() {
        enqueue("a")
        successes.getValue("a")("a")
        enqueue("b")
        assertEquals(listOf("start a", "uploaded a", "start b"), events)
    }

    @Test fun synchronousUploadsAreAllDone() {
        repeat(5) { index ->
            queue.enqueue<Int>({ onSuccess, _ -> onSuccess(index) }, { events.add("uploaded $it") }, { events.add("failed") })
        }
        assertEquals(List(5) { "uploaded $it" }, events)
    }

    @Test fun failedUploadIsRetriedBeforeTheNextOne() {
        enqueue("a")
        enqueue("b")
        errors.getValue("a")("oops")
        assertEquals(listOf("start a"), events)
        assertEquals(1, retries.size)

        retry()
        successes.getValue("a")("a")
        assertEquals(listOf("start a", "start a", "uploaded a", "start b"), events)
    }

    @Test fun uploadFailsWhenTriesAreOver() {
        enqueue("a")
        enqueue("b")
        repeat(UploadQueue.TRIES - 1) { index ->
            errors.getValue("a")("oops $index")
            retry()
        }
        errors.getValue("a")("last oops")

        assertTrue(retries.isEmpty())
        assertEquals(List(UploadQueue.TRIES) { "start a" } + listOf("failed a: last oops", "start b"), events)
    }

    @Test fun attemptIsReportedOnce() {
        enqueue("a")
        enqueue("b")
        enqueue("c")
        successes.getValue("a")("a")
        successes.getValue("a")("a again")
        errors.getValue("a")("oops")

        assertTrue(retries.isEmpty())
        assertEquals(listOf("start a", "uploaded a", "start b"), events)
    }

    @Test fun queueSurvivesThrowingCallback() {
        queue.enqueue<String>({ onSuccess, _ ->
            try {
                onSuccess("a")
            } catch (e: IllegalStateException) {
                events.add("thrown")
            }
        }, { throw IllegalStateException() }, {})
        enqueue("b")
        assertEquals(listOf("thrown", "start b"), events)
    }
}
