package com.pebblify.youtube.innertube

/**
 * One channel a login carries.
 *
 * [pageId] is the brand channel (numeric delegated page ID); it is null for the account's own
 * channel, which is exactly the distinction `X-Goog-PageId` needs. [dataSyncId] is the channel/
 * account id sent as `onBehalfOfUser`.
 */
data class AccountChannel(
    val name: String,
    val pageId: String?,
    val dataSyncId: String?,
    val selected: Boolean,
)

/**
 * Reads the channels out of YouTube's account-menu / account-switcher response.
 *
 * Deliberately tolerant rather than path-based: the switcher's JSON has moved twice and a strict
 * walk breaks silently on the third move.
 */
internal fun parseAccountChannels(body: String): List<AccountChannel> {
    val root = runCatching { org.json.JSONObject(body) }.getOrNull() ?: return emptyList()
    val found = mutableListOf<AccountChannel>()
    collectAccounts(root, found)
    val distinct = found.distinctBy { it.dataSyncId }
    if (distinct.isEmpty()) return emptyList()
    // The menu marks the channel you are on; when it marks none, the first is the one it opened at.
    val selected = distinct.firstOrNull { it.selected } ?: distinct.first()
    return distinct.map { it.copy(selected = it.dataSyncId == selected.dataSyncId) }
}

/**
 * One account per object, so the name and the page id come from the same channel.
 *
 * Pairing them by position was the bug: a channel with no name shifted every name after it, and the
 * page id is the account's identity, so a shifted one acts on the wrong channel.
 */
private fun collectAccounts(
    value: Any?,
    out: MutableList<AccountChannel>,
) {
    when (value) {
        is org.json.JSONObject -> {
            val id =
                listOf("externalChannelId", "browseId")
                    .firstNotNullOfOrNull { key ->
                        value.optString(key).takeIf { it.startsWith("UC") && it.length > 20 }
                    }
            if (id != null) {
                val name =
                    value.optJSONObject("accountName")
                        ?.let { it.optString("simpleText").ifBlank { it.optString("content") } }
                        ?.takeIf { it.isNotBlank() }
                out +=
                    AccountChannel(
                        name = name ?: id,
                        pageId = value.optString("pageId").takeIf { it.isNotBlank() && it.all(Char::isDigit) },
                        dataSyncId = id,
                        selected = value.optBoolean("isSelected", false),
                    )
            }
            val keys = value.keys()
            while (keys.hasNext()) collectAccounts(value.opt(keys.next()), out)
        }

        is org.json.JSONArray -> {
            for (index in 0 until value.length()) collectAccounts(value.opt(index), out)
        }
    }
}
