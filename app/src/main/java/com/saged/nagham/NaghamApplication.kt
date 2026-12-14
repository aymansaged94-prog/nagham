package com.saged.nagham

import android.app.Application
import com.saged.nagham.playback.EqualizerController
import com.saged.nagham.playback.PlayerManager

/**
 * One PlayerManager and one EqualizerController for the whole app, created before
 * any screen exists. Screens come and go; the player and its effects keep their
 * connection.
 */
class NaghamApplication : Application() {

    lateinit var playerManager: PlayerManager
        private set

    lateinit var equalizerController: EqualizerController
        private set

    override fun onCreate() {
        super.onCreate()
        equalizerController = EqualizerController(this)
        playerManager = PlayerManager(this)
        playerManager.connect()
    }
}
