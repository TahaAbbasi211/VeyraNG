package com.veyra.vpn.data.vpn

import android.content.Context
import go.Seq
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.File

import java.util.concurrent.atomic.AtomicBoolean

/** Small wrapper that initializes gomobile/Xray exactly once per process. */
object XrayEngine {

    private val initialized = AtomicBoolean(false)

    @Synchronized
    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        try {
            val app = context.applicationContext
            val prefs = app.getSharedPreferences("veyra_core", Context.MODE_PRIVATE)
            // Xray requires the basekey to decode to exactly 32 bytes. A key stored by an
            // older build (a dashed UUID -> 27 bytes) makes every core start fail, so an
            // invalid stored value is replaced with the v2rayNG-style ANDROID_ID key.
            val stored = prefs.getString("environment_key", null)
                ?.takeIf { BaseKeyProvider.isValid(it) }
            val key = stored ?: BaseKeyProvider.fromAndroidId(
                android.provider.Settings.Secure.getString(
                    app.contentResolver,
                    android.provider.Settings.Secure.ANDROID_ID,
                ) ?: "",
            ).also {
                prefs.edit().putString("environment_key", it).apply()
            }
            val assetDir = app.getDir("assets", Context.MODE_PRIVATE)
            copyGeoAssets(app, assetDir)
            Seq.setContext(app)
            Libv2ray.initCoreEnv(assetDir.absolutePath, key)
        } catch (error: Throwable) {
            initialized.set(false)
            throw error
        }
    }

    private fun copyGeoAssets(context: Context, targetDir: File) {
        targetDir.mkdirs()
        listOf("geoip.dat", "geosite.dat", "geoip-only-cn-private.dat").forEach { name ->
            runCatching {
                val target = File(targetDir, name)
                if (target.exists() && target.length() > 0L) return@runCatching
                context.assets.open(name).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    fun newController(handler: CoreCallbackHandler): CoreController {
        return Libv2ray.newCoreController(handler)
    }

    fun version(): String? = runCatching { Libv2ray.checkVersionX() }.getOrNull()

    fun measureDelay(context: Context, server: com.veyra.vpn.domain.model.Server): Int? {
        initialize(context)
        val config = com.veyra.vpn.data.subscription.XrayConfigBuilder.build(server, includeTun = false)
        val value = Libv2ray.measureOutboundDelay(config, "https://cp.cloudflare.com/generate_204")
        return if (value > 0L) value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else null
    }
}
