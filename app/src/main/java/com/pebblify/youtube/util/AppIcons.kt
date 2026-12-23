package com.pebblify.youtube.util

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.pebblify.youtube.R

/** A launcher alias: its manifest suffix, the name the picker shows and the adaptive icon it installs. */
data class LauncherIcon(
    val suffix: String,
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int,
)

object AppIcons {
    /** Component name prefix shared by every alias (the application id namespace). */
    const val NAMESPACE = "com.pebblify.youtube"

    /** The alias enabled by default in the manifest. Used as a safe fallback. */
    const val DEFAULT_SUFFIX = ".IconPtSageLight"

    /**
     * Every launcher alias, in manifest declaration order. A shipped alias is never removed or renamed:
     * a user who picked it would be left with no launcher entry after the update. Retire an icon by
     * pointing its alias at new art instead.
     */
    val ALL: List<LauncherIcon> =
        listOf(
            LauncherIcon(".IconPtSageLight", R.string.icon_name_pt_stonesagelight, R.mipmap.ic_launcher_pt_stonesagelight),
            LauncherIcon(".IconPtStoneBlack", R.string.icon_name_pt_stoneblack, R.mipmap.ic_launcher_pt_stoneblack),
            LauncherIcon(".IconPtSageDark", R.string.icon_name_pt_stonesagedark, R.mipmap.ic_launcher_pt_stonesagedark),
            LauncherIcon(".IconPtAmberLight", R.string.icon_name_pt_stoneamberlight, R.mipmap.ic_launcher_pt_stoneamberlight),
            LauncherIcon(".IconPtAmberDark", R.string.icon_name_pt_stoneamberdark, R.mipmap.ic_launcher_pt_stoneamberdark),
            LauncherIcon(".IconPtClayLight", R.string.icon_name_pt_stoneclaylight, R.mipmap.ic_launcher_pt_stoneclaylight),
            LauncherIcon(".IconPtClayDark", R.string.icon_name_pt_stoneclaydark, R.mipmap.ic_launcher_pt_stoneclaydark),
            LauncherIcon(".IconPtRoseLight", R.string.icon_name_pt_stoneroselight, R.mipmap.ic_launcher_pt_stoneroselight),
            LauncherIcon(".IconPtRoseDark", R.string.icon_name_pt_stonerosedark, R.mipmap.ic_launcher_pt_stonerosedark),
            LauncherIcon(".IconPtLavenderLight", R.string.icon_name_pt_stonelavenderlight, R.mipmap.ic_launcher_pt_stonelavenderlight),
            LauncherIcon(".IconPtLavenderDark", R.string.icon_name_pt_stonelavenderdark, R.mipmap.ic_launcher_pt_stonelavenderdark),
            LauncherIcon(".IconPtOceanLight", R.string.icon_name_pt_stoneoceanlight, R.mipmap.ic_launcher_pt_stoneoceanlight),
            LauncherIcon(".IconPtOceanDark", R.string.icon_name_pt_stoneoceandark, R.mipmap.ic_launcher_pt_stoneoceandark),
            LauncherIcon(".IconPtRedLight", R.string.icon_name_pt_stoneredlight, R.mipmap.ic_launcher_pt_stoneredlight),
            LauncherIcon(".IconPtRedDark", R.string.icon_name_pt_stonereddark, R.mipmap.ic_launcher_pt_stonereddark),
            LauncherIcon(".IconPtGreenLight", R.string.icon_name_pt_stonegreenlight, R.mipmap.ic_launcher_pt_stonegreenlight),
            LauncherIcon(".IconPtGreenDark", R.string.icon_name_pt_stonegreendark, R.mipmap.ic_launcher_pt_stonegreendark),
            LauncherIcon(".IconPtMintLight", R.string.icon_name_pt_stonemintlight, R.mipmap.ic_launcher_pt_stonemintlight),
            LauncherIcon(".IconPtMintDark", R.string.icon_name_pt_stonemintdark, R.mipmap.ic_launcher_pt_stonemintdark),
            LauncherIcon(".IconPtCyanLight", R.string.icon_name_pt_stonecyanlight, R.mipmap.ic_launcher_pt_stonecyanlight),
            LauncherIcon(".IconPtCyanDark", R.string.icon_name_pt_stonecyandark, R.mipmap.ic_launcher_pt_stonecyandark),
            LauncherIcon(".IconPtIndigoLight", R.string.icon_name_pt_stoneindigolight, R.mipmap.ic_launcher_pt_stoneindigolight),
            LauncherIcon(".IconPtIndigoDark", R.string.icon_name_pt_stoneindigodark, R.mipmap.ic_launcher_pt_stoneindigodark),
            LauncherIcon(".IconPtMagentaLight", R.string.icon_name_pt_stonemagentalight, R.mipmap.ic_launcher_pt_stonemagentalight),
            LauncherIcon(".IconPtMagentaDark", R.string.icon_name_pt_stonemagentadark, R.mipmap.ic_launcher_pt_stonemagentadark),
            LauncherIcon(".IconPtStoneMono", R.string.icon_name_pt_stonemono, R.mipmap.ic_launcher_pt_stonemono),
            LauncherIcon(".IconPtStoneMonoDark", R.string.icon_name_pt_stonemonodark, R.mipmap.ic_launcher_pt_stonemonodark),
        )

    val ALL_SUFFIXES: List<String> = ALL.map { it.suffix }

    fun icon(suffix: String): LauncherIcon = ALL.firstOrNull { it.suffix == suffix } ?: ALL.first { it.suffix == DEFAULT_SUFFIX }
}
