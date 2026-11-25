package com.akiskounellis.dailytasks

import com.akiskounellis.dailytasks.data.SaveQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Rapid changes are saved one at a time, never out of order, and the last change is always written. */
class SaveQueueTest {
    @Test fun writesNeverOverlapAndTheLatestValueWins() {
        val scope = CoroutineScope(SupervisorJob())
        val running = AtomicInteger(0)
        val overlapped = AtomicInteger(0)
        val written = Collections.synchronizedList(mutableListOf<Int>())
        val lastWritten = CountDownLatch(1)
        val queue = SaveQueue<Int>(scope, Dispatchers.IO, write = { value ->
            if (running.incrementAndGet() > 1) overlapped.incrementAndGet()
            Thread.sleep(5)
            written += value
            running.decrementAndGet()
            if (value == 200) lastWritten.countDown()
        })
        for (i in 1..200) queue.submit(i)
        assertTrue("last value written", lastWritten.await(5, TimeUnit.SECONDS))
        assertEquals(0, overlapped.get())
        assertEquals(200, written.last())
        // Values waiting behind a running save are replaced, never written out of order.
        assertEquals(written.sorted(), written.toList())
        assertTrue("waiting values were conflated", written.size < 200)
        scope.cancel()
    }

    @Test fun failedWritesAreReported() {
        val scope = CoroutineScope(SupervisorJob())
        val results = Collections.synchronizedList(mutableListOf<Boolean>())
        val done = CountDownLatch(2)
        val queue = SaveQueue<Int>(scope, Dispatchers.IO, write = { value ->
            if (value == 1) throw java.io.IOException("disk full")
        }, onResult = { ok -> results += ok; done.countDown() })
        queue.submit(1)
        Thread.sleep(100)
        queue.submit(2)
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertFalse(results[0])
        assertTrue(results[1])
        scope.cancel()
    }

    @Test fun aValueWaitingWhenClosedIsStillWritten() {
        val scope = CoroutineScope(SupervisorJob())
        val written = CountDownLatch(1)
        val queue = SaveQueue<Int>(scope, Dispatchers.IO, write = { written.countDown() })
        queue.submit(1)
        queue.close()
        assertTrue(written.await(5, TimeUnit.SECONDS))
        scope.cancel()
    }
}
