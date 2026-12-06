package com.shifttv.app

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

class LivePlayer(context: Context, private val onStatus: (String?) -> Unit) {

    private val http = DefaultHttpDataSource.Factory()
        .setUserAgent(Http.UA)
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(20_000)

    val exo: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(http))
        .build()

    private val handler = Handler(Looper.getMainLooper())
    private var channel: Channel? = null
    private var attempt = 0
    private var asHls = false
    private var ambiguous = false

    init {
        exo.playWhenReady = true
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    attempt = 0
                    onStatus(null)
                } else if (state == Player.STATE_BUFFERING) {
                    onStatus("Buffering…")
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                retry()
            }
        })
    }

    fun play(ch: Channel) {
        handler.removeCallbacksAndMessages(null)
        channel = ch
        attempt = 0
        val last = Uri.parse(ch.url).lastPathSegment.orEmpty()
        asHls = ch.url.contains(".m3u8", ignoreCase = true)
        ambiguous = !asHls && !last.contains('.')
        onStatus("Loading…")
        load()
    }

    private fun load() {
        val ch = channel ?: return
        val builder = MediaItem.Builder().setUri(ch.url)
        if (asHls) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        exo.setMediaItem(builder.build())
        exo.prepare()
        exo.play()
    }

    private fun retry() {
        attempt++
        if (attempt > 5) {
            onStatus("Can't play this channel")
            return
        }
        if (ambiguous) asHls = !asHls
        onStatus("Reconnecting…")
        val wait = if (attempt == 1 && ambiguous) 0L else 2000L
        handler.postDelayed({ load() }, wait)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        exo.release()
    }
}
