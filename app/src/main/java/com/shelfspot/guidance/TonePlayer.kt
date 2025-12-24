package com.shelfspot.guidance

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.shelfspot.R
import com.shelfspot.guidance.model.Direction

class TonePlayer(context: Context) {

    private val soundPool: SoundPool
    private val toneMap: Map<Direction, Int>
    private val loadedSounds = mutableSetOf<Int>()

    private var lastPlayedMs = 0L

    companion object {
        private const val DIRECTION_TONE_INTERVAL_MS = 120
        private const val FOUND_TONE_INTERVAL_MS = 250
    }

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(audioAttributes)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSounds.add(sampleId)
            } else {
                Log.e("TonePlayer", "Failed to load sound: $sampleId")
            }
        }

        toneMap = mapOf(
            Direction.LEFT to soundPool.load(context, R.raw.tone_left, 1),
            Direction.RIGHT to soundPool.load(context, R.raw.tone_right, 1),
            Direction.UP to soundPool.load(context, R.raw.tone_up, 1),
            Direction.DOWN to soundPool.load(context, R.raw.tone_down, 1),
            Direction.FOUND to soundPool.load(context, R.raw.tone_found, 1)
        )
    }

    fun play(direction: Direction, nowMs: Long) {
        val interval = if (direction == Direction.FOUND) FOUND_TONE_INTERVAL_MS else DIRECTION_TONE_INTERVAL_MS
        if (nowMs - lastPlayedMs < interval) {
            return
        }

        val soundId = toneMap[direction]
        if (soundId != null && loadedSounds.contains(soundId)) {
            soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
            lastPlayedMs = nowMs
        } else {
             Log.w("TonePlayer", "Sound for direction $direction not loaded yet.")
        }
    }

    fun release() {
        soundPool.release()
    }
}
