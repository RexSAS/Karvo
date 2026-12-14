package com.karvo.ui.racers

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.common.util.UnstableApi

/**
 * A racer's video on ExoPlayer: it starts the picture only once the sound really plays (no run-then-freeze at play,
 * Bluetooth headphones included) and changes speed without a hiccup. Loops, starts paused.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class]) // SeekParameters, video format: stable in practice
class ExoVideo(context: Context, uri: Uri) {
    internal val player: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        setMediaItem(MediaItem.fromUri(uri))
        repeatMode = Player.REPEAT_MODE_ONE
        setSeekParameters(SeekParameters.EXACT) // frame stepping lands on the exact frame
        prepare()
    }

    private var _playing by mutableStateOf(false)
    var playing: Boolean
        get() = _playing
        set(v) { _playing = v; player.playWhenReady = v }

    private var _muted by mutableStateOf(false)
    var muted: Boolean
        get() = _muted
        set(v) {
            _muted = v
            // Muted = no audio track at all: the picture then runs on its own clock and starts at once, instead of
            // waiting for the sound output (Bluetooth takes most of a second) to get going.
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, v).build()
        }

    private var _speed by mutableFloatStateOf(1f)
    /** Playback speed (slow motion below 1); the pitch of the sound stays. */
    var speed: Float
        get() = _speed
        set(v) { _speed = v; player.setPlaybackSpeed(v) }

    var durationMs by mutableIntStateOf(0)
        private set
    var positionMs by mutableIntStateOf(0)
        internal set
    /** Width / height as shown; 0 until known. */
    var aspect by mutableFloatStateOf(0f)
        private set

    /** One frame's length from the video's frame rate; 1/30 s when it doesn't say. */
    val frameMs: Float get() = player.videoFormat?.frameRate?.takeIf { it in 10f..240f }?.let { 1000f / it } ?: (1000f / 30)

    init {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) durationMs = player.duration.coerceAtLeast(0).toInt()
            }

            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.width == 0 || size.height == 0) return
                val turned = size.unappliedRotationDegrees % 180 != 0
                val w = size.width * size.pixelWidthHeightRatio
                aspect = if (turned) size.height / w else w / size.height
            }
        })
    }

    fun seekTo(ms: Int) {
        positionMs = ms
        player.seekTo(ms.toLong())
    }

    internal fun release() = player.release()
}

/** The video fitted inside the space, centred; the position follows every frame while playing. */
@Composable
fun ExoVideoSurface(video: ExoVideo, modifier: Modifier = Modifier) {
    DisposableEffect(video) { onDispose { video.release() } }
    LaunchedEffect(video, video.playing) {
        while (video.playing) withFrameMillis { video.positionMs = video.player.currentPosition.toInt() }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        // One surface for the whole life of the page (swapping it would blink); sized to the video once known.
        AndroidView(
            factory = { SurfaceView(it).also(video.player::setVideoSurfaceView) },
            onRelease = { video.player.clearVideoSurfaceView(it) },
            modifier = if (video.aspect > 0f) Modifier.aspectRatio(video.aspect) else Modifier.fillMaxSize(),
        )
    }
}
