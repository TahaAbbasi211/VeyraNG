package com.veyra.vpn.data.fake

import com.veyra.vpn.domain.model.SampleApp
import com.veyra.vpn.domain.model.TrafficInfo
import java.util.concurrent.TimeUnit

object FakeCatalog {
    val sampleApps: List<SampleApp> = listOf(
        SampleApp("telegram", "Telegram", "#2AABEE"),
        SampleApp("whatsapp", "WhatsApp", "#25D366"),
        SampleApp("instagram", "Instagram", "#E1306C"),
        SampleApp("youtube", "YouTube", "#FF0033"),
        SampleApp("spotify", "Spotify", "#1DB954"),
        SampleApp("chrome", "Chrome", "#4285F4"),
        SampleApp("gmail", "Gmail", "#EA4335"),
        SampleApp("maps", "Maps", "#34A853"),
        SampleApp("netflix", "Netflix", "#E50914"),
        SampleApp("banking", "Community Bank", "#7C6CFF"),
    )

    fun initialTraffic(nowMillis: Long = System.currentTimeMillis()): TrafficInfo {
        val gib = 1024L * 1024L * 1024L
        return TrafficInfo(
            totalBytes = 100L * gib,
            usedBytes = 51L * gib + 430L * 1024L * 1024L,
            expiresAtMillis = nowMillis + TimeUnit.DAYS.toMillis(38),
        )
    }
}
