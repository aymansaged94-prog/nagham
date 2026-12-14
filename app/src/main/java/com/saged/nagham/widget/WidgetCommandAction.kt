package com.saged.nagham.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

/**
 * Runs when a widget button is tapped. Glance turns the tap into a pending intent
 * that reaches this callback even when the app process has been killed, which is
 * what lets the widget keep working from the launcher.
 */
class WidgetCommandAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val command = PlaybackCommand.fromKey(parameters[COMMAND_KEY]) ?: return
        sendPlaybackCommand(context, command)
    }

    companion object {
        val COMMAND_KEY = ActionParameters.Key<String>("nova_widget_command")
    }
}
