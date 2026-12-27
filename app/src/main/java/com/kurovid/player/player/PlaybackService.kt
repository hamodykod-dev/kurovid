package com.kurovid.player.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kurovid.player.KuroVidApp
import com.kurovid.player.MainActivity
import com.kurovid.player.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe registry allowing custom per-stream HTTP headers (User-Agent, Referer)
 * to be forwarded seamlessly through ExoPlayer's HttpDataSource.
 */
object PlaybackHeaderRegistry {
    private val headersByUrl = ConcurrentHashMap<String, Map<String, String>>()
    private val headersByHost = ConcurrentHashMap<String, Map<String, String>>()

    fun register(url: String, headers: Map<String, String>) {
        val host = try { android.net.Uri.parse(url).host?.lowercase() } catch (_: Exception) { null }
        if (headers.isNotEmpty()) {
            headersByUrl[url] = headers
            if (!host.isNullOrBlank()) headersByHost[host] = headers
        } else {
            headersByUrl.remove(url)
            if (!host.isNullOrBlank()) headersByHost.remove(host)
        }
    }

    fun get(url: String): Map<String, String> {
        headersByUrl[url]?.let { return it }
        val host = try { android.net.Uri.parse(url).host?.lowercase() } catch (_: Exception) { null }
        return if (!host.isNullOrBlank()) headersByHost[host].orEmpty() else emptyMap()
    }
}

/**
 * Global runtime bridge for audio loudness boost (100%..200%) attached to ExoPlayer's audio session.
 */
object AudioBoostController {
    private var enhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    var currentBoostPercent: Int = 100
        private set

    fun attachAudioSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        if (currentSessionId == sessionId && enhancer != null) return
        release()
        try {
            enhancer = LoudnessEnhancer(sessionId).apply {
                val gainMb = boostPercentToGainMb(currentBoostPercent)
                setTargetGain(gainMb)
                enabled = gainMb > 0
            }
            currentSessionId = sessionId
        } catch (_: Exception) {
            enhancer = null
        }
    }

    fun setBoostPercent(percent: Int) {
        currentBoostPercent = percent.coerceIn(100, 200)
        try {
            val gainMb = boostPercentToGainMb(currentBoostPercent)
            enhancer?.let {
                it.setTargetGain(gainMb)
                it.enabled = gainMb > 0
            }
        } catch (_: Exception) {
        }
    }

    private fun boostPercentToGainMb(percent: Int): Int {
        // Maps 100% -> 0 mB, 200% -> +1200 mB (+12 dB)
        return ((percent - 100).coerceIn(0, 100) * 12)
    }

    fun release() {
        try {
            enhancer?.release()
        } catch (_: Exception) {
        }
        enhancer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setUserAgent("KUROVID/${com.kurovid.player.BuildConfig.VERSION_NAME} (Android; Media3)")

        val dynamicHttpFactory = DataSource.Factory {
            val base = httpFactory.createDataSource()
            object : DataSource by base {
                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    val custom = PlaybackHeaderRegistry.get(dataSpec.uri.toString())
                    custom.forEach { (key, value) ->
                        if (key.isNotBlank() && value.isNotBlank()) {
                            base.setRequestProperty(key, value)
                        }
                    }
                    return base.open(dataSpec)
                }
            }
        }

        val dataSourceFactory = DefaultDataSource.Factory(this, dynamicHttpFactory)

        val renderersFactory = DefaultRenderersFactory(this)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_000, 2_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val trackSelector = androidx.media3.exoplayer.trackselection.DefaultTrackSelector(this).apply {
            parameters = buildUponParameters()
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(false)
                .setExceedVideoConstraintsIfNecessary(true)
                .build()
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setVideoScalingMode(C.VIDEO_SCALING_MODE_SCALE_TO_FIT)
            .setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioBoostController.attachAudioSession(audioSessionId)
            }
        })

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(KuroVidApp.PLAYBACK_CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_kurovid_notification)
        setMediaNotificationProvider(notificationProvider)

        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioBoostController.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }
}
