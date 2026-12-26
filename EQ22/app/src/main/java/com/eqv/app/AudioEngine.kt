package com.eqv.app

import android.media.audiofx.DynamicsProcessing
import kotlin.math.log10

/** Preamp + boost -> 5-band EQ -> limiter, on the global output mix (session 0).
 *  Session 0 is deprecated and some phones ignore or refuse it. */
object AudioEngine {
    // Upper edge of each band in Hz
    private val cutoffs = floatArrayOf(120f, 460f, 1800f, 7000f, 20000f)
    private var fx: DynamicsProcessing? = null

    fun apply(on: Boolean, boost: Float, preamp: Float, gains: List<Float>): Boolean = try {
        val dp = fx ?: create().also { fx = it }
        // 200% is twice the amplitude, about +6 dB
        dp.setInputGainAllChannelsTo(preamp + 20f * log10(boost / 100f))
        gains.forEachIndexed { i, g ->
            dp.setPreEqBandAllChannelsTo(i, DynamicsProcessing.EqBand(true, cutoffs[i], g))
        }
        dp.enabled = on
        true
    } catch (e: RuntimeException) {
        fx?.release()
        fx = null
        false
    }

    private fun create(): DynamicsProcessing {
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2, true, cutoffs.size, false, 0, false, 0, true
        ).build()
        return DynamicsProcessing(0, 0, config).also {
            it.setLimiterAllChannelsTo(
                DynamicsProcessing.Limiter(true, true, 0, 1f, 60f, 10f, -1f, 0f)
            )
        }
    }
}
