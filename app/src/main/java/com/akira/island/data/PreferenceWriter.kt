package com.akira.island.data

import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Coalesce rapid slider edits. An older encode must never overwrite a flush or a reset. */
internal class PreferenceWriter<T : Any>(
    private val encode: (T) -> String,
    private val write: (String) -> Unit,
) {
    private var revision = 0L
    private var pending: T? = null
    private var task: java.util.concurrent.ScheduledFuture<*>? = null

    @Synchronized fun submit(value: T) {
        pending = value
        val ticket = ++revision
        task?.cancel(false)
        task = worker.schedule({
            val text = encode(value)
            synchronized(this) {
                if (ticket == revision) {
                    write(text)
                    pending = null
                }
            }
        }, 120, TimeUnit.MILLISECONDS)
    }

    @Synchronized fun flush() {
        val value = pending ?: return
        revision++
        task?.cancel(false)
        write(encode(value))
        pending = null
    }

    companion object {
        private val worker = ScheduledThreadPoolExecutor(1) { run ->
            Thread(run, "island-preferences").apply { isDaemon = true }
        }.apply { removeOnCancelPolicy = true }
    }
}
