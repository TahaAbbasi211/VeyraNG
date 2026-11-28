package com.veyra.vpn.data.fake

import com.veyra.vpn.domain.model.TrafficInfo
import java.util.concurrent.TimeUnit

/**
 * Local preview data for the activation screen only. This is the documented preview backend
 * (activation code VEYRA-2026); no real account or backend exists yet.
 */
object FakeCatalog {

    fun initialTraffic(nowMillis: Long = System.currentTimeMillis()): TrafficInfo {
        val gib = 1024L * 1024L * 1024L
        return TrafficInfo(
            totalBytes = 100L * gib,
            usedBytes = 51L * gib + 430L * 1024L * 1024L,
            expiresAtMillis = nowMillis + TimeUnit.DAYS.toMillis(38),
        )
    }
}
