package com.coding.iperf3client.iperf

/** Why a test failed, as far as it can be told from the message iperf3 leaves behind. */
sealed interface IperfError {
    data object ServerBusy : IperfError
    data object ConnectionRefused : IperfError
    data object UnknownHost : IperfError
    data object TimedOut : IperfError
    data object NetworkUnreachable : IperfError
    data object ConnectionLost : IperfError
    data object LocalNetworkBlocked : IperfError
    data object UnsupportedCongestionControl : IperfError

    /** Anything else, in iperf3's own words. */
    data class Other(val message: String) : IperfError

    companion object {
        private val knownMessages = listOf(
            "server is busy" to ServerBusy,
            "unable to set TCP_CONGESTION" to UnsupportedCongestionControl,
            "Connection refused" to ConnectionRefused,
            "No address associated with hostname" to UnknownHost,
            "Name or service not known" to UnknownHost,
            "nodename nor servname" to UnknownHost,
            "Temporary failure in name resolution" to UnknownHost,
            "Try again" to UnknownHost,
            "Operation not permitted" to LocalNetworkBlocked,
            "Network is unreachable" to NetworkUnreachable,
            "No route to host" to NetworkUnreachable,
            "timed out" to TimedOut,
            "Operation now in progress" to TimedOut,
            "idle timeout" to ConnectionLost,
            "Connection reset" to ConnectionLost,
            "Broken pipe" to ConnectionLost,
            "Software caused connection abort" to ConnectionLost,
            "control socket has closed unexpectedly" to ConnectionLost,
            "server has terminated" to ConnectionLost,
        )

        fun fromMessage(message: String): IperfError =
            knownMessages.firstOrNull { (text, _) -> message.contains(text, ignoreCase = true) }?.second
                ?: Other(message)
    }
}
