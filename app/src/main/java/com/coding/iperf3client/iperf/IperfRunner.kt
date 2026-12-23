package com.coding.iperf3client.iperf

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.IOException

/** A test in progress. */
interface IperfTest {
    /**
     * Everything iperf3 reports until it exits. Can be collected once, and cancelling the
     * collection kills the test.
     */
    val events: Flow<IperfEvent>

    /** Asks iperf3 to end the test early. [events] still delivers the figures up to that point. */
    fun stop()

    /** Ends the test at once, for when iperf3 no longer responds. */
    fun kill()
}

fun interface IperfRunner {
    /** @throws IOException when iperf3 cannot be started. */
    fun start(config: TestConfig): IperfTest
}

/**
 * Runs the bundled iperf3 executable in a process of its own. iperf3 keeps global state and calls
 * exit() on errors, neither of which the app's process could live with.
 */
class ProcessIperfRunner(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : IperfRunner {
    private val executable = File(context.applicationInfo.nativeLibraryDir, EXECUTABLE_NAME)
    private val temporaryDirectory: File = context.cacheDir

    override fun start(config: TestConfig): IperfTest {
        val command = listOf(executable.path) + IperfCommand.arguments(config)
        val process = ProcessBuilder(command)
            // Warnings on stderr are not JSON, the parser skips them. Merged so the pipe never fills up
            .redirectErrorStream(true)
            .apply { environment()["TMPDIR"] = temporaryDirectory.path }
            .start()
        return ProcessIperfTest(process, dispatcher)
    }

    private companion object {
        const val EXECUTABLE_NAME = "libiperf3.so"
    }
}

private class ProcessIperfTest(
    private val process: Process,
    dispatcher: CoroutineDispatcher,
) : IperfTest {
    override val events: Flow<IperfEvent> = flow {
        try {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.mapNotNull(IperfEventParser::parse).forEach { emit(it) }
            }
        } catch (e: IOException) {
            // Killing the process closes the stream under the reader, which is how a test is meant to end
            if (process.isAlive) throw e
        } finally {
            kill()
        }
    }.flowOn(dispatcher)

    /** The launcher built into the executable ends the test once its stdin closes. */
    override fun stop() {
        try {
            process.outputStream.close()
        } catch (_: IOException) {
            // Already gone
        }
    }

    override fun kill() {
        process.destroyForcibly()
    }
}
