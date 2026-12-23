package com.coding.iperf3client.iperf

import com.coding.iperf3client.data.ResultDao
import com.coding.iperf3client.data.TestResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

sealed interface SessionState {
    data object Idle : SessionState

    data class Active(
        val config: TestConfig,
        val phase: Phase = Phase.Connecting,
        /** Of all turns so far, on one common clock. */
        val samples: List<IntervalSample> = emptyList(),
        /** The direction being tested right now. */
        val turn: Direction = config.turns.first().direction,
    ) : SessionState

    data class Completed(val result: TestResult) : SessionState

    data class Failed(val config: TestConfig, val error: IperfError) : SessionState

    enum class Phase { Connecting, Running, Stopping }
}

/**
 * The one test that can run at a time. It belongs to the app rather than to a screen, so a test
 * carries on through rotation and navigation.
 *
 * [start], [stop] and [dismiss] are meant to be called from the main thread, which [scope] is
 * expected to run on as well.
 */
class TestSession(
    private val runner: IperfRunner,
    private val results: ResultDao,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Idle)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var test: IperfTest? = null

    fun start(config: TestConfig) {
        if (_state.value is SessionState.Active) return
        _state.value = SessionState.Active(config)
        scope.launch {
            _state.value = run(config)
            test = null
        }
    }

    /** Ends the test early and keeps what it measured so far. */
    fun stop() {
        val test = test ?: return
        updateActive { it.copy(phase = SessionState.Phase.Stopping) }
        test.stop()
        scope.launch {
            delay(STOP_GRACE_PERIOD)
            test.kill()
        }
    }

    /** Clears a finished test to make room for the next one. */
    fun dismiss() {
        _state.update { if (it is SessionState.Active) it else SessionState.Idle }
    }

    private val isStopping: Boolean
        get() = (_state.value as? SessionState.Active)?.phase == SessionState.Phase.Stopping

    private suspend fun run(config: TestConfig): SessionState {
        val startedAt = now()
        var summary = TestSummary()
        config.turns.forEachIndexed { index, turn ->
            if (index > 0 && !isStopping) delay(TURN_PAUSE)
            if (isStopping) return@forEachIndexed

            var outcome = run(turn, startSeconds = measuredSeconds())
            // After the first turn it is most likely our own last one that keeps the server busy
            var retries = if (index > 0) BUSY_RETRIES else 0
            while (outcome.error == IperfError.ServerBusy && retries-- > 0 && !isStopping) {
                delay(BUSY_PAUSE)
                if (!isStopping) outcome = run(turn, startSeconds = measuredSeconds())
            }
            val turnSummary = outcome.summary
            if (!isStopping) {
                outcome.error?.let { return SessionState.Failed(config, it) }
                if (turnSummary == null) return SessionState.Failed(config, IperfError.Other(""))
            }
            // Without a sample there is nothing behind the figures but zeros
            if (turnSummary != null && outcome.hasSamples) {
                summary = TestSummary(
                    download = summary.download ?: turnSummary.download,
                    upload = summary.upload ?: turnSummary.upload,
                )
            }
        }

        val stopped = isStopping
        if (summary == TestSummary()) {
            return if (stopped) SessionState.Idle else SessionState.Failed(config, IperfError.Other(""))
        }
        val result = TestResult(
            startedAtMillis = startedAt,
            config = config,
            summary = summary,
            samples = (_state.value as SessionState.Active).samples,
            stoppedEarly = stopped,
        )
        return SessionState.Completed(result.copy(id = results.save(result)))
    }

    /** Runs iperf3 once, for one of the turns of a test. */
    private suspend fun run(turn: TestConfig, startSeconds: Double): Outcome {
        updateActive { it.copy(phase = SessionState.Phase.Connecting, turn = turn.direction) }
        val outcome = Outcome(startSeconds)
        // Leaves time to connect before the test and to exchange results after it
        val timeLimit = (turn.omitSeconds + turn.durationSeconds).seconds + OVERRUN_ALLOWANCE
        try {
            val test = runner.start(turn).also { test = it }
            withTimeoutOrNull(timeLimit) { test.events.collect(outcome::handle) }
                ?: outcome.fail(IperfError.ConnectionLost)
        } catch (e: IOException) {
            outcome.fail(IperfError.Other(e.message.orEmpty()))
        }
        return outcome
    }

    /** How much has been measured so far, which is where the clock of the next turn starts. */
    private fun measuredSeconds(): Double =
        (_state.value as? SessionState.Active)?.samples?.lastOrNull { !it.omitted }?.endSeconds ?: 0.0

    private inner class Outcome(private val startSeconds: Double) {
        var error: IperfError? = null
            private set
        var summary: TestSummary? = null
            private set
        var hasSamples = false
            private set

        fun handle(event: IperfEvent) {
            when (event) {
                IperfEvent.Started -> updateActive {
                    if (it.phase == SessionState.Phase.Connecting) it.copy(phase = SessionState.Phase.Running) else it
                }

                is IperfEvent.Interval -> {
                    hasSamples = true
                    val sample = event.sample.copy(
                        startSeconds = startSeconds + event.sample.startSeconds,
                        endSeconds = startSeconds + event.sample.endSeconds,
                    )
                    updateActive { it.copy(samples = it.samples + sample) }
                }

                is IperfEvent.Failed -> error = event.error
                is IperfEvent.Finished -> summary = event.summary
            }
        }

        /** Keeps what iperf3 itself had to say, if anything. */
        fun fail(reason: IperfError) {
            error = error ?: reason
        }
    }

    private fun updateActive(transform: (SessionState.Active) -> SessionState.Active) {
        _state.update { if (it is SessionState.Active) transform(it) else it }
    }

    private companion object {
        val OVERRUN_ALLOWANCE = 20.seconds
        val STOP_GRACE_PERIOD = 3.seconds

        /** For the server to get ready for the next turn. */
        val TURN_PAUSE = 500.milliseconds
        val BUSY_PAUSE = 1500.milliseconds
        const val BUSY_RETRIES = 3
    }
}
