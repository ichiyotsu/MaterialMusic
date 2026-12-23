package com.tokimusic.app.data.api

import org.json.JSONObject

/** Only human-readable catalog fields; numeric provider IDs are not comparable genres. */
internal fun explicitGenre(track: JSONObject): String =
    sequenceOf("genreName", "genre_name", "genre").mapNotNull { key ->
        val value = (track.opt(key) as? String)?.trim() ?: return@mapNotNull null
        value.takeIf {
            it.length in 2..60 && it.any(Char::isLetter) &&
                it.lowercase() !in setOf("unknown", "null", "none", "其他", "未知")
        }
    }.firstOrNull().orEmpty()
