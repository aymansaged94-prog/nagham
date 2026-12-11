package com.saged.nagham

import android.app.Application
import com.saged.nagham.playback.PlayerManager

/**
 * One PlayerManager for the whole app, created before any screen exists.
 * Screens come and go; the player keeps its connection.
 */
class NaghamApplication : Application() {

    lateinit var playerManager: PlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        playerManager = PlayerManager(this)
        playerManager.connect()
    }
}
