package com.saged.nagham.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * The display serif used for the big headlines.
 *
 * The design boards ask for a high-contrast serif in the Playfair Display /
 * EB Garamond family. A licensed copy belongs in res/font as display_serif.ttf;
 * when that file is present this picks it up by name and every headline switches
 * to it with no code change. When it is missing, the platform serif is used
 * instead, which is Noto Serif on most Android phones, so the size hierarchy and
 * the layout still match the boards.
 */
object NaghamFonts {

    private const val RESOURCE_NAME = "display_serif"

    @Volatile
    private var bundledId: Int = 0

    /** Called once from the activity, before anything is drawn. */
    fun resolve(context: Context) {
        bundledId = runCatching {
            context.resources.getIdentifier(RESOURCE_NAME, "font", context.packageName)
        }.getOrDefault(0)
    }

    val serif: FontFamily
        get() = if (bundledId != 0) {
            FontFamily(
                listOf(
                    Font(bundledId, FontWeight.Normal, FontStyle.Normal),
                    Font(bundledId, FontWeight.Medium, FontStyle.Normal),
                    Font(bundledId, FontWeight.SemiBold, FontStyle.Normal),
                    Font(bundledId, FontWeight.Bold, FontStyle.Normal),
                ),
            )
        } else {
            FontFamily.Serif
        }
}

/** The family every headline in the app is set in. */
val DisplaySerif: FontFamily get() = NaghamFonts.serif
