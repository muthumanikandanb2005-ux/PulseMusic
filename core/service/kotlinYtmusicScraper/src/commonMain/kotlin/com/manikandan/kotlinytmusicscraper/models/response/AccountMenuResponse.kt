package com.manikandan.kotlinytmusicscraper.models.response

import com.manikandan.kotlinytmusicscraper.models.AccountInfo
import com.manikandan.kotlinytmusicscraper.models.Runs
import com.manikandan.kotlinytmusicscraper.models.Thumbnails
import kotlinx.serialization.Serializable

@Serializable
data class AccountMenuResponse(
    val actions: List<Action>,
) {
    @Serializable
    data class Action(
        val openPopupAction: OpenPopupAction,
    ) {
        @Serializable
        data class OpenPopupAction(
            val popup: Popup,
        ) {
            @Serializable
            data class Popup(
                val multiPageMenuRenderer: MultiPageMenuRenderer,
            ) {
                @Serializable
                data class MultiPageMenuRenderer(
                    val header: Header?,
                ) {
                    @Serializable
                    data class Header(
                        val activeAccountHeaderRenderer: ActiveAccountHeaderRenderer,
                    ) {
                        @Serializable
                        data class ActiveAccountHeaderRenderer(
                            val accountName: Runs? = null,
                            val accountPhoto: Thumbnails? = null,
                            val channelHandle: Runs? = null,
                        ) {
                            fun toAccountInfo() =
                                AccountInfo(
                                    name = accountName?.runs?.firstOrNull()?.text ?: "YouTube Music",
                                    email = channelHandle?.runs?.firstOrNull()?.text ?: "",
                                    pageId = null,
                                    thumbnails = accountPhoto?.thumbnails.orEmpty(),
                                )
                        }
                    }
                }
            }
        }
    }
}