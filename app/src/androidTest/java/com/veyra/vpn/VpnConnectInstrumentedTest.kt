package com.veyra.vpn

import android.content.Intent
import android.net.VpnService
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.data.vpn.VpnRuntime
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.service.VeyraVpnService
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Device verification without the UI: starts the VPN service exactly like the Connect
 * button does and observes the runtime phase. Skips gracefully when the harness is run
 * without link extras; a locked screen does not matter for this path.
 */
@RunWith(JUnit4::class)
class VpnConnectInstrumentedTest {

    private fun arg(name: String): String? =
        InstrumentationRegistry.getArguments().getString(name)

    @Test
    fun connect_reachesConnectedOrSurfacesRealError() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val link = arg("rawLink")
        if (link.isNullOrBlank()) {
            Log.e("VeyraVPN", "no rawLink extra - skipping")
            return
        }
        val name = arg("name") ?: "instrumented"

        val prepare = VpnService.prepare(context)
        assertNull(
            "VPN consent missing; VpnService.prepare returned a launch intent",
            prepare,
        )

        val parsed = ProxyLinkParser.parse(link)
        assertTrue("rawLink could not be parsed", parsed != null)

        val intent = Intent(context, VeyraVpnService::class.java)
            .setAction(VeyraVpnService.ACTION_CONNECT)
            .putExtra(VeyraVpnService.EXTRA_LINK, link)
            .putExtra(VeyraVpnService.EXTRA_NAME, name)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (error: Throwable) {
            Log.e("VeyraVPN", "FGS start denied: ${error.javaClass.simpleName}: ${error.message}")
            throw error
        }

        var waited = 0
        var phase = VpnRuntime.connection.value.phase
        while (phase != VpnPhase.CONNECTED && phase != VpnPhase.ERROR && waited < 30_000) {
            Thread.sleep(500)
            waited += 500
            phase = VpnRuntime.connection.value.phase
        }
        val message = VpnRuntime.connection.value.errorMessage
        Log.e("VeyraVPN", "instrumentation final phase=$phase error=$message")

        assertTrue(
            "expected CONNECTED, got phase=$phase error=$message (after ${waited}ms)",
            phase == VpnPhase.CONNECTED,
        )
    }
}
