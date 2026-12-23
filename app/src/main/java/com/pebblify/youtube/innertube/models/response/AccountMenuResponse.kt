package com.pebblify.youtube.innertube.models.response

import com.pebblify.youtube.innertube.models.AccountInfo
import com.pebblify.youtube.innertube.models.Run
import com.pebblify.youtube.innertube.models.Thumbnails
import kotlinx.serialization.Serializable

@Serializable
data class AccountMenuText(
    val runs: List<Run>? = null,
    val simpleText: String? = null,
) {
    fun textOrNull(): String? =
        simpleText?.takeIf { it.isNotBlank() }
            ?: runs?.joinToString("") { it.text }?.takeIf { it.isNotBlank() }
}

@Serializable
data class AccountMenuResponse(
    val actions: List<Action> = emptyList(),
) {
    @Serializable
    data class Action(
        val openPopupAction: OpenPopupAction? = null,
        val getMultiPageMenuAction: GetMultiPageMenuAction? = null,
    ) {
        fun menuRenderer(): MultiPageMenuRenderer? =
            openPopupAction?.popup?.multiPageMenuRenderer
                ?: getMultiPageMenuAction?.menu?.multiPageMenuRenderer

        @Serializable
        data class OpenPopupAction(
            val popup: Popup? = null,
        )

        @Serializable
        data class GetMultiPageMenuAction(
            val menu: Popup? = null,
        )

        @Serializable
        data class Popup(
            val multiPageMenuRenderer: MultiPageMenuRenderer? = null,
        )

        @Serializable
        data class MultiPageMenuRenderer(
            val header: Header? = null,
        ) {
            @Serializable
            data class Header(
                val activeAccountHeaderRenderer: ActiveAccountHeaderRenderer? = null,
            ) {
                @Serializable
                data class ActiveAccountHeaderRenderer(
                    val accountName: AccountMenuText? = null,
                    val email: AccountMenuText? = null,
                    val channelHandle: AccountMenuText? = null,
                    val accountPhoto: Thumbnails? = null,
                ) {
                    fun toAccountInfo(): AccountInfo? {
                        val name = accountName?.textOrNull() ?: return null
                        return AccountInfo(
                            name = name,
                            email = email?.textOrNull(),
                            channelHandle = channelHandle?.textOrNull(),
                            thumbnailUrl = accountPhoto?.thumbnails?.lastOrNull()?.url,
                        )
                    }
                }
            }
        }
    }
}
