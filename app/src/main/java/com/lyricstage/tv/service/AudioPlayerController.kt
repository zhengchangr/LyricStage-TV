package com.lyricstage.tv.service

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class AudioPlayerController(
    context: Context,
    private val onPlayingChanged: (Boolean) -> Unit,
    private val onDurationChanged: (Long) -> Unit,
    private val onTrackEnded: () -> Unit,
    private val onError: (String) -> Unit
) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                onPlayingChanged(isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val dur = player.duration
                    if (dur > 0) onDurationChanged(dur)
                } else if (playbackState == Player.STATE_ENDED) {
                    onTrackEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onPlayingChanged(false)
                onError("音频加载失败，可能是版权受限或需要扫码登录网易云账号")
            }
        })
    }

    fun playUrl(url: String, volume: Float = 0.9f) {
        player.setMediaItem(MediaItem.fromUri(url))
        player.volume = volume.coerceIn(0f, 1f)
        player.prepare()
        player.playWhenReady = true
    }

    fun togglePlay() {
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun play() {
        player.play()
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms.coerceAtLeast(0L))
    }

    fun setVolume(vol: Float) {
        player.volume = vol.coerceIn(0f, 1f)
    }

    fun currentPositionMs(): Long = player.currentPosition.coerceAtLeast(0L)

    fun release() {
        player.release()
    }
}
