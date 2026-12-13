package ru.dm1sh.xix.chats.messages.chat.base

/**
 * runs uploads one by one and gives a failed one more tries:
 * vk recommends to repeat the upload with a new upload server.
 * exactly one of the callbacks is invoked for every upload.
 * must be used from a single thread
 *
 * @param retryLater invokes the action after a pause
 */
class UploadQueue(private val retryLater: (() -> Unit) -> Unit) {

    private val uploads = ArrayDeque<Upload<*>>()
    private var isBusy = false

    /**
     * @param attempt performs the whole upload once and reports either a result or an error
     */
    fun <T> enqueue(
            attempt: (onSuccess: (T) -> Unit, onError: (String) -> Unit) -> Unit,
            onUploaded: (T) -> Unit,
            onFailed: (String) -> Unit
    ) {
        uploads.addLast(Upload(attempt, onUploaded, onFailed))
        if (!isBusy) {
            runNext()
        }
    }

    private fun runNext() {
        val upload = uploads.removeFirstOrNull()
        isBusy = upload != null
        upload?.run(TRIES)
    }

    private inner class Upload<T>(
            private val attempt: (onSuccess: (T) -> Unit, onError: (String) -> Unit) -> Unit,
            private val onUploaded: (T) -> Unit,
            private val onFailed: (String) -> Unit
    ) {

        fun run(triesLeft: Int) {
            // an attempt may report twice
            var isReported = false
            attempt({ result ->
                if (!isReported) {
                    isReported = true
                    finish { onUploaded(result) }
                }
            }, { error ->
                if (!isReported) {
                    isReported = true
                    if (triesLeft > 1) {
                        retryLater { run(triesLeft - 1) }
                    } else {
                        finish { onFailed(error) }
                    }
                }
            })
        }

        private fun finish(report: () -> Unit) {
            try {
                report()
            } finally {
                runNext()
            }
        }
    }

    companion object {
        const val TRIES = 3
    }
}
