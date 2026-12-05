package com.simpleser.app

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Plays in the background, with the media notification, lock screen and headset
 * buttons provided by Media3. Saves the position of episodes every few seconds, and pauses
 * 2 seconds between two episodes played one after the other.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private lateinit var positions: Positions
    private lateinit var downloads: Downloads
    private val handler = Handler(Looper.getMainLooper())

    /** Starts the next episode after the short pause between two episodes, if still pending. */
    private var resumeAfterGap: Runnable? = null

    private fun cancelGap() {
        resumeAfterGap?.let(handler::removeCallbacks)
        resumeAfterGap = null
    }

    private val saver = object : Runnable {
        override fun run() {
            savePosition()
            handler.postDelayed(this, SAVE_EVERY_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        positions = Positions(this)
        downloads = Downloads(this)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(15_000)
            .setSeekForwardIncrementMs(30_000)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                handler.removeCallbacks(saver)
                if (isPlaying) handler.postDelayed(saver, SAVE_EVERY_MS) else savePosition()
            }

            private var currentId: String? = null

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Went on to the next episode in the queue by itself: the last one is finished,
                // and the new one starts where it was left.
                // A short pause between the two, so one doesn't run straight into the other.
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    currentId?.let(positions::markDone)
                    val saved = mediaItem?.mediaId?.let(positions::get) ?: 0L
                    if (saved > 0) player.seekTo(saved)
                    cancelGap()
                    player.pause()
                    val id = mediaItem?.mediaId
                    resumeAfterGap = Runnable {
                        resumeAfterGap = null
                        if (player.currentMediaItem?.mediaId == id) player.play()
                    }.also { handler.postDelayed(it, GAP_MS) }
                } else {
                    cancelGap() // the user picked something else
                }
                currentId = mediaItem?.mediaId
                // Tell the download cleanup which episode not to delete.
                downloads.playing = mediaItem?.mediaId
            }

            // The user pressed play during the pause: nothing left to wait for.
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) cancelGap()
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    player.currentMediaItem?.mediaId?.let(positions::markDone)
                }
            }
        })

        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(object : MediaSession.Callback {
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                    mediaItems.map { item ->
                        val uri = item.requestMetadata.mediaUri
                        if (item.localConfiguration == null && uri != null) item.buildUpon().setUri(uri).build()
                        else item
                    }.toMutableList()
                )
            })
            .build()
    }

    private fun savePosition() {
        val player = session?.player ?: return
        val id = player.currentMediaItem?.mediaId ?: return
        if (player.playbackState == Player.STATE_ENDED) return
        positions.save(id, player.currentPosition)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Swiping the app away stops playback only if nothing is playing. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(saver)
        cancelGap()
        savePosition()
        downloads.playing = null
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private companion object {
        const val SAVE_EVERY_MS = 5_000L

        /** The pause between two episodes played one after the other. */
        const val GAP_MS = 2_000L
    }
}
