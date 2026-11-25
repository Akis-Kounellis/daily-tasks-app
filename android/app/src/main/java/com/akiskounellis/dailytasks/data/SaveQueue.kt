package com.akiskounellis.dailytasks.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Saves one value at a time, always the latest. Rapid changes never write in parallel or out of order:
 * a value submitted while a save runs replaces any value still waiting, and is written next.
 * [onResult] reports whether each write succeeded (called on [dispatcher]).
 */
class SaveQueue<T>(
    scope: CoroutineScope,
    dispatcher: CoroutineDispatcher,
    private val write: (T) -> Unit,
    private val onResult: (Boolean) -> Unit = {},
) {
    private val pending = Channel<T>(Channel.CONFLATED)

    init {
        scope.launch(dispatcher) {
            for (value in pending) {
                val ok = try {
                    write(value)
                    true
                } catch (e: Exception) {
                    false
                }
                onResult(ok)
            }
        }
    }

    fun submit(value: T) {
        pending.trySend(value)
    }

    /** Stops taking new values; one still waiting is written first. */
    fun close() {
        pending.close()
    }
}
