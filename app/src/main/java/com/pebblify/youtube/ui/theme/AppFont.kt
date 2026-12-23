package com.pebblify.youtube.ui.theme

import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.pebblify.youtube.R
import java.io.File

/** The font the app draws its text in. Stored by [storageId], so entries can be renamed freely. */
enum class AppFont(
    val storageId: String,
) {
    SYSTEM("system"),
    CONDENSED("condensed"),
    SERIF("serif"),

    /** Google Sans Flex, the face Minus Plus draws in. Bundled, so it works offline. */
    GOOGLE_SANS("google_sans"),
    CUSTOM("custom"),
    ;

    companion object {
        fun fromStorage(id: String?): AppFont = entries.firstOrNull { it.storageId == id } ?: SYSTEM
    }
}

private val CondensedWeights =
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

/**
 * The family for [font]. A custom font comes from [customFile] through [loadCustom], which must only
 * return a family for a file it could actually read; anything missing or unreadable is the system font.
 */
fun appFontFamily(
    font: AppFont,
    customFile: File?,
    loadCustom: (File) -> FontFamily?,
): FontFamily =
    when (font) {
        AppFont.SYSTEM -> PebbleFontFamily
        AppFont.CONDENSED -> FontFamily(CondensedWeights.map { Font(DeviceFontFamilyName("sans-serif-condensed"), it) })
        AppFont.SERIF -> FontFamily.Serif
        AppFont.GOOGLE_SANS ->
            FontFamily(
                CondensedWeights.map { weight ->
                    Font(R.font.google_sans_flex, weight)
                },
            )
        AppFont.CUSTOM -> customFile?.takeIf { it.isFile }?.let(loadCustom) ?: PebbleFontFamily
    }
