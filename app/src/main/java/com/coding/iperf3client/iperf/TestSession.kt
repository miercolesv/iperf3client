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
import kotlin.time.Duration.Companion.seconds

sealed interface SessionState {
    data object Idle : SessionState

    data class Active(
        val config: TestConfig,
        val phase: Phase = Phase.Connecting,
        val samples: List<IntervalSample> = emptyList(),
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

    private suspend fun run(config: TestConfig): SessionState {
        val startedAt = now()
        val outcome = Outcome()

        // Leaves time to connect before the test and to exchange results after it
        val timeLimit = (config.omitSeconds + config.durationSeconds).seconds + OVERRUN_ALLOWANCE
        val finishedInTime = try {
            val test = runner.start(config).also { test = it }
            withTimeoutOrNull(timeLimit) { test.events.collect(outcome::handle) } != null
        } catch (e: IOException) {
            return SessionState.Failed(config, IperfError.Other(e.message.orEmpty()))
        }

        val active = _state.value as SessionState.Active
        val stopped = active.phase == SessionState.Phase.Stopping
        val error = outcome.error
        val summary = outcome.summary
        return when {
            error != null && !stopped -> SessionState.Failed(config, error)
            !finishedInTime && !stopped -> SessionState.Failed(config, IperfError.ConnectionLost)
            summary != null && active.samples.isNotEmpty() -> {
                val result = TestResult(
                    startedAtMillis = startedAt,
                    config = config,
                    summary = summary,
                    samples = active.samples,
                    stoppedEarly = stopped,
                )
                SessionState.Completed(result.copy(id = results.save(result)))
            }

            stopped -> SessionState.Idle
            else -> SessionState.Failed(config, IperfError.Other(""))
        }
    }

    private inner class Outcome {
        var error: IperfError? = null
            private set
        var summary: TestSummary? = null
            private set

        fun handle(event: IperfEvent) {
            when (event) {
                IperfEvent.Started -> updateActive {
                    if (it.phase == SessionState.Phase.Connecting) it.copy(phase = SessionState.Phase.Running) else it
                }

                is IperfEvent.Interval -> updateActive { it.copy(samples = it.samples + event.sample) }
                is IperfEvent.Failed -> error = event.error
                is IperfEvent.Finished -> summary = event.summary
            }
        }
    }

    private fun updateActive(transform: (SessionState.Active) -> SessionState.Active) {
        _state.update { if (it is SessionState.Active) transform(it) else it }
    }

    private companion object {
        val OVERRUN_ALLOWANCE = 20.seconds
        val STOP_GRACE_PERIOD = 3.seconds
    }
}
