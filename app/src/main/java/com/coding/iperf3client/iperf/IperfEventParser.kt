package com.coding.iperf3client.iperf

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement

/** Reads the lines iperf3 prints with `--json-stream`, one JSON object per event. */
object IperfEventParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** The event on [line], or null for one the app has no use for or cannot read. */
    fun parse(line: String): IperfEvent? = try {
        val envelope = json.decodeFromString<Envelope>(line)
        when (envelope.event) {
            "start" -> IperfEvent.Started
            "interval" -> json.decodeFromJsonElement<IntervalData>(envelope.data).toEvent()
            "error" -> (envelope.data as? JsonPrimitive)?.contentOrNull
                ?.let { IperfEvent.Failed(IperfError.fromMessage(it)) }

            "end" -> IperfEvent.Finished(json.decodeFromJsonElement<EndData>(envelope.data).toSummary())
            else -> null
        }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    @Serializable
    private class Envelope(val event: String, val data: JsonElement)

    @Serializable
    private class Sum(
        val start: Double = 0.0,
        val end: Double = 0.0,
        val bytes: Long = 0,
        @SerialName("bits_per_second") val bitsPerSecond: Double = 0.0,
        val retransmits: Long? = null,
        @SerialName("jitter_ms") val jitterMs: Double? = null,
        @SerialName("lost_packets") val lostPackets: Long? = null,
        val packets: Long? = null,
        val omitted: Boolean = false,
        /** Whether this device was the one sending. */
        val sender: Boolean = false,
    ) {
        fun toRate() = Rate(
            bitsPerSecond = bitsPerSecond,
            bytes = bytes,
            retransmits = retransmits,
            jitterMs = jitterMs,
            lostPackets = lostPackets,
            packets = packets,
        )
    }

    @Serializable
    private class IntervalData(
        val sum: Sum,
        @SerialName("sum_bidir_reverse") val reverse: Sum? = null,
    ) {
        fun toEvent(): IperfEvent {
            val sums = listOfNotNull(sum, reverse)
            return IperfEvent.Interval(
                IntervalSample(
                    startSeconds = sum.start,
                    endSeconds = sum.end,
                    download = sums.firstOrNull { !it.sender }?.toRate(),
                    upload = sums.firstOrNull { it.sender }?.toRate(),
                    omitted = sum.omitted,
                )
            )
        }
    }

    @Serializable
    private class EndData(
        val streams: List<StreamEnd> = emptyList(),
        @SerialName("sum_sent") val sent: Sum? = null,
        @SerialName("sum_received") val received: Sum? = null,
        @SerialName("sum_sent_bidir_reverse") val sentReverse: Sum? = null,
        @SerialName("sum_received_bidir_reverse") val receivedReverse: Sum? = null,
    ) {
        fun toSummary(): TestSummary? {
            val main = combine(sent, received)
            val reverse = combine(sentReverse, receivedReverse)
            // The sums are inconsistent about which side they describe, the streams are not
            val mainIsUpload = streams.firstOrNull()?.sender ?: return null
            return when {
                main == null && reverse == null -> null
                mainIsUpload -> TestSummary(download = reverse, upload = main)
                else -> TestSummary(download = main, upload = reverse)
            }
        }

        /**
         * What arrived is the true throughput, while retransmits are only known to the sender.
         * A test stopped halfway never learns the other side's figures and reports them as zero,
         * in which case this device's own have to do.
         */
        private fun combine(sent: Sum?, received: Sum?): Rate? = when {
            received != null && received.bytes > 0 ->
                received.toRate().copy(retransmits = sent?.retransmits)

            sent != null && sent.bytes > 0 -> Rate(
                bitsPerSecond = sent.bitsPerSecond,
                bytes = sent.bytes,
                retransmits = sent.retransmits,
            )

            else -> received?.toRate()
        }
    }

    @Serializable
    private class StreamEnd(
        @SerialName("sender") val tcp: Side? = null,
        val udp: Side? = null,
    ) {
        val sender: Boolean? get() = (tcp ?: udp)?.sender

        @Serializable
        class Side(val sender: Boolean = false)
    }
}
