package com.veyra.vpn.domain.model

/**
 * Buckets for raw core/engine error text. The UI shows one localized, human sentence per
 * bucket above the preserved raw message, plus a copy action.
 */
enum class VpnErrorCategory {
    PERMISSION_DENIED,
    CONFIG_INVALID,
    TUN_INTERFACE,
    TIMEOUT,
    CORE_STOPPED,
    OTHER,
}

object ErrorPresenter {

    /** Classifies a raw error message without altering it. Never returns a blank mapping. */
    fun classify(rawMessage: String?): VpnErrorCategory {
        val text = rawMessage?.lowercase() ?: return VpnErrorCategory.OTHER
        return when {
            "permission" in text -> VpnErrorCategory.PERMISSION_DENIED
            "timed out" in text || "timeout" in text -> VpnErrorCategory.TIMEOUT
            "tun" in text && "fd" in text -> VpnErrorCategory.TUN_INTERFACE
            "refused to create the vpn interface" in text -> VpnErrorCategory.TUN_INTERFACE
            "config error" in text ||
                "config load error" in text ||
                "not supported" in text ||
                "unsupported" in text ||
                "is missing" in text ||
                "is invalid" in text ||
                "invalid" in text && ("link" in text || "port" in text || "credential" in text) ->
                VpnErrorCategory.CONFIG_INVALID
            "stopped unexpectedly" in text ||
                "did not resume" in text ||
                "did not enter its running state" in text ->
                VpnErrorCategory.CORE_STOPPED
            else -> VpnErrorCategory.OTHER
        }
    }
}
