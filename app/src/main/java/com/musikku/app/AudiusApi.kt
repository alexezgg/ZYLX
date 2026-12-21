package com.musikku.app

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class Artwork(
    @SerialName("480x480") val big: String? = null,
    @SerialName("150x150") val small: String? = null,
)

@Serializable
data class AudiusUser(val name: String = "")

@Serializable
data class Track(
    val id: String,
    val title: String,
    val user: AudiusUser = AudiusUser(),
    val artwork: Artwork? = null,
    val duration: Int = 0,
)

@Serializable
data class TrackList(val data: List<Track> = emptyList())

object AudiusApi {
    const val BASE = "https://api.audius.co/v1"
    const val APP = "MusikKu"

    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun fetch(path: String, vararg params: Pair<String, String>): List<Track> =
        withContext(Dispatchers.IO) {
            val url = "$BASE/$path".toHttpUrl().newBuilder().apply {
                params.forEach { (k, v) -> addQueryParameter(k, v) }
                addQueryParameter("app_name", APP)
            }.build()
            client.newCall(Request.Builder().url(url).build()).execute().use { res ->
                check(res.isSuccessful) { "HTTP ${res.code}" }
                json.decodeFromString<TrackList>(res.body!!.string()).data
            }
        }

    suspend fun trending(): List<Track> = fetch("tracks/trending")

    suspend fun search(query: String): List<Track> = fetch("tracks/search", "query" to query)
}

fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id)
        .setUri("${AudiusApi.BASE}/tracks/$id/stream?app_name=${AudiusApi.APP}")
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(user.name)
                .setArtworkUri(artwork?.big?.let { Uri.parse(it) })
                .build()
        )
        .build()
