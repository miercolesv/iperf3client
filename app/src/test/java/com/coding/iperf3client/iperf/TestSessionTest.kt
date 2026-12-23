package com.coding.iperf3client.iperf

import com.coding.iperf3client.data.ResultDao
import com.coding.iperf3client.data.TestResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TestSessionTest {
    private val config = TestConfig(host = "example.org", durationSeconds = 10)
    private val sample = IntervalSample(0.0, 1.0, download = Rate(8e6, 1_000_000))
    private val summary = TestSummary(download = Rate(8e6, 1_000_000))

    private val results = FakeResultDao()
    private val test = FakeTest()

    private fun TestScope.session(runner: IperfRunner = IperfRunner { test }) =
        TestSession(runner, results, backgroundScope, now = { 42 })

    @Test
    fun `finished test is saved`() = runTest {
        val session = session()
        session.start(config)
        runCurrent()
        assertEquals(SessionState.Active(config), session.state.value)

        test.send(IperfEvent.Started, IperfEvent.Interval(sample))
        runCurrent()
        assertEquals(
            SessionState.Active(config, SessionState.Phase.Running, listOf(sample)),
            session.state.value,
        )

        test.send(IperfEvent.Finished(summary))
        test.end()
        runCurrent()
        val saved = results.saved.value.single()
        assertEquals(TestResult(1, 42, config, summary, listOf(sample), stoppedEarly = false), saved)
        assertEquals(SessionState.Completed(saved), session.state.value)
    }

    @Test
    fun `failed test is reported but not saved`() = runTest {
        val session = session()
        session.start(config)
        test.send(IperfEvent.Failed(IperfError.ServerBusy), IperfEvent.Finished(null))
        test.end()
        runCurrent()

        assertEquals(SessionState.Failed(config, IperfError.ServerBusy), session.state.value)
        assertTrue(results.saved.value.isEmpty())
    }

    @Test
    fun `stopped test keeps what it measured`() = runTest {
        val session = session()
        session.start(config)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample))
        runCurrent()
        session.stop()
        assertTrue(test.stopped)

        test.send(IperfEvent.Failed(IperfError.Other("interrupt")), IperfEvent.Finished(summary))
        test.end()
        runCurrent()
        assertTrue((session.state.value as SessionState.Completed).result.stoppedEarly)
    }

    @Test
    fun `test stopped before any data goes back to idle`() = runTest {
        val session = session()
        session.start(config)
        runCurrent()
        session.stop()
        test.end()
        runCurrent()

        assertEquals(SessionState.Idle, session.state.value)
    }

    @Test
    fun `test that ignores a stop is killed`() = runTest {
        val session = session()
        session.start(config)
        runCurrent()
        session.stop()
        advanceTimeBy(4.seconds)

        assertTrue(test.killed)
        assertEquals(SessionState.Idle, session.state.value)
    }

    @Test
    fun `test that never ends counts as a lost connection`() = runTest {
        val session = session()
        session.start(config)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample))
        advanceTimeBy(60.seconds)

        assertEquals(SessionState.Failed(config, IperfError.ConnectionLost), session.state.value)
    }

    @Test
    fun `iperf3 that cannot be started is a failure`() = runTest {
        val session = session { throw IOException("no such file") }
        session.start(config)
        runCurrent()

        assertEquals(SessionState.Failed(config, IperfError.Other("no such file")), session.state.value)
    }

    @Test
    fun `output that cannot be read is a failure`() = runTest {
        val session = session()
        session.start(config)
        test.send(IperfEvent.Started)
        test.end(IOException("read failed"))
        runCurrent()

        assertEquals(SessionState.Failed(config, IperfError.Other("read failed")), session.state.value)
    }

    private val both = config.copy(direction = Direction.Bidirectional)
    private val uploadSample = IntervalSample(0.0, 1.0, upload = Rate(4e6, 500_000))
    private val uploadSummary = TestSummary(upload = Rate(4e6, 500_000))

    @Test
    fun `both directions are tested one after the other`() = runTest {
        val upload = FakeTest()
        val started = mutableListOf<Direction>()
        val session = session {
            started += it.direction
            if (it.direction == Direction.Download) test else upload
        }
        session.start(both)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample))
        runCurrent()
        assertEquals(listOf(Direction.Download), started)

        test.send(IperfEvent.Finished(summary))
        test.end()
        advanceTimeBy(1.seconds)
        assertEquals(listOf(Direction.Download, Direction.Upload), started)
        assertEquals(Direction.Upload, (session.state.value as SessionState.Active).turn)

        upload.send(IperfEvent.Started, IperfEvent.Interval(uploadSample), IperfEvent.Finished(uploadSummary))
        upload.end()
        runCurrent()
        val result = (session.state.value as SessionState.Completed).result
        assertEquals(TestSummary(summary.download, uploadSummary.upload), result.summary)
        assertEquals(listOf(sample, uploadSample.copy(startSeconds = 1.0, endSeconds = 2.0)), result.samples)
    }

    @Test
    fun `server still busy with the first direction is given time`() = runTest {
        val upload = FakeTest()
        val busy = FakeTest().apply {
            send(IperfEvent.Failed(IperfError.ServerBusy), IperfEvent.Finished(null))
            end()
        }
        val runs = ArrayDeque(listOf(test, busy, upload))
        val session = session { runs.removeFirst() }
        session.start(both)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample), IperfEvent.Finished(summary))
        test.end()
        upload.send(IperfEvent.Started, IperfEvent.Interval(uploadSample), IperfEvent.Finished(uploadSummary))
        upload.end()
        advanceTimeBy(5.seconds)

        val result = (session.state.value as SessionState.Completed).result
        assertEquals(TestSummary(summary.download, uploadSummary.upload), result.summary)
    }

    @Test
    fun `stopping the first direction skips the second`() = runTest {
        var runs = 0
        val session = session { runs++; test }
        session.start(both)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample))
        runCurrent()
        session.stop()
        test.send(IperfEvent.Finished(summary))
        test.end()
        advanceTimeBy(5.seconds)

        assertEquals(1, runs)
        assertEquals(summary, (session.state.value as SessionState.Completed).result.summary)
    }

    @Test
    fun `stopping between the directions keeps the first`() = runTest {
        var runs = 0
        val session = session { runs++; test }
        session.start(both)
        test.send(IperfEvent.Started, IperfEvent.Interval(sample), IperfEvent.Finished(summary))
        test.end()
        runCurrent()
        session.stop()
        advanceTimeBy(5.seconds)

        assertEquals(1, runs)
        assertTrue((session.state.value as SessionState.Completed).result.stoppedEarly)
    }

    private class FakeTest : IperfTest {
        private val channel = Channel<IperfEvent>(Channel.UNLIMITED)
        var stopped = false
            private set
        var killed = false
            private set

        override val events: Flow<IperfEvent> = channel.consumeAsFlow()

        fun send(vararg events: IperfEvent) = events.forEach { channel.trySend(it) }

        fun end(cause: Throwable? = null) {
            channel.close(cause)
        }

        override fun stop() {
            stopped = true
        }

        override fun kill() {
            killed = true
            end()
        }
    }

    private class FakeResultDao : ResultDao {
        val saved = MutableStateFlow(emptyList<TestResult>())

        override fun observeAll(): Flow<List<TestResult>> = saved

        override fun observe(id: Long): Flow<TestResult?> = saved.map { all -> all.find { it.id == id } }

        override suspend fun save(result: TestResult): Long {
            val id = saved.value.size + 1L
            saved.value += result.copy(id = id)
            return id
        }

        override suspend fun delete(id: Long) {
            saved.value = saved.value.filter { it.id != id }
        }
    }
}
