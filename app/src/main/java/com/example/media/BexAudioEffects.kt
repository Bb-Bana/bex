package com.example.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.model.EqBandState
import com.example.data.model.EqPreset
import com.example.data.model.EqualizerState

class BexAudioEffects {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = 0

    fun attach(sessionId: Int, currentState: EqualizerState): EqualizerState {
        if (sessionId <= 0 || sessionId == attachedSessionId) return currentState
        release()
        attachedSessionId = sessionId

        var hwAvailable = false
        val bands = mutableListOf<EqBandState>()

        runCatching {
            val eq = Equalizer(0, sessionId)
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val numBands = eq.numberOfBands.toInt().coerceAtMost(5)
            for (i in 0 until numBands) {
                val freqHz = (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(1)
                val label = if (freqHz >= 1000) {
                    val khz = freqHz / 1000f
                    if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
                } else {
                    "${freqHz}Hz"
                }
                val targetLevel = currentState.bands.getOrNull(i)?.levelMb?.coerceIn(minMb, maxMb) ?: 0
                eq.setBandLevel(i.toShort(), targetLevel.toShort())
                bands.add(EqBandState(i, label, freqHz, targetLevel, minMb, maxMb))
            }
            eq.enabled = currentState.enabled
            equalizer = eq
            hwAvailable = true
        }

        runCatching {
            bassBoost = BassBoost(0, sessionId).apply {
                setStrength(currentState.bassBoostStrength.coerceIn(0, 1000).toShort())
                enabled = currentState.enabled
            }
        }

        runCatching {
            virtualizer = Virtualizer(0, sessionId).apply {
                setStrength(currentState.virtualizerStrength.coerceIn(0, 1000).toShort())
                enabled = currentState.enabled
            }
        }

        return currentState.copy(
            hardwareAvailable = hwAvailable,
            bands = if (bands.isNotEmpty()) bands else currentState.bands,
        )
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
        runCatching { virtualizer?.enabled = enabled }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        runCatching {
            val eq = equalizer ?: return
            val range = eq.bandLevelRange
            val clamped = levelMb.coerceIn(range[0].toInt(), range[1].toInt())
            eq.setBandLevel(bandIndex.toShort(), clamped.toShort())
        }
    }

    fun applyPreset(preset: EqPreset, state: EqualizerState): EqualizerState {
        val updatedBands = state.bands.mapIndexed { idx, band ->
            val target = (preset.offsetsMb.getOrNull(idx) ?: 0).coerceIn(band.minMb, band.maxMb)
            setBandLevel(idx, target)
            band.copy(levelMb = target)
        }
        return state.copy(preset = preset, bands = updatedBands)
    }

    fun setBassBoost(strength: Int) {
        runCatching { bassBoost?.setStrength(strength.coerceIn(0, 1000).toShort()) }
    }

    fun setVirtualizer(strength: Int) {
        runCatching { virtualizer?.setStrength(strength.coerceIn(0, 1000).toShort()) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = 0
    }
}
