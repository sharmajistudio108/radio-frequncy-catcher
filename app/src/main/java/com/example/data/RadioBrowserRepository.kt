package com.example.data

import com.example.model.RadioCategory
import com.example.model.RadioStation
import com.example.model.RadioStationDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class RadioBrowserRepository {

    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, RadioStationDto::class.java)
    private val listAdapter = moshi.adapter<List<RadioStationDto>>(listType)

    suspend fun fetchStations(
        category: RadioCategory,
        searchQuery: String,
        limit: Int = 45
    ): Result<List<RadioStation>> = withContext(Dispatchers.IO) {
        try {
            val trimmed = searchQuery.trim()
            val path = buildString {
                if (trimmed.isNotEmpty()) {
                    val q = URLEncoder.encode(trimmed, "UTF-8")
                    append("/json/stations/search?name=$q&hidebroken=true&lastcheckok=1&order=clickcount&reverse=true&limit=$limit")
                } else if (category.countryCode != null) {
                    val cc = URLEncoder.encode(category.countryCode, "UTF-8")
                    append("/json/stations/search?countrycode=$cc&hidebroken=true&lastcheckok=1&order=clickcount&reverse=true&limit=$limit")
                } else if (category.tag != null) {
                    val tag = URLEncoder.encode(category.tag, "UTF-8")
                    append("/json/stations/search?tag=$tag&hidebroken=true&lastcheckok=1&order=clickcount&reverse=true&limit=$limit")
                } else {
                    append("/json/stations/topclick/$limit?hidebroken=true")
                }
            }

            val stations = executeWithMirrorFallback(path)
                .filter { it.lastcheckok == 1 || trimmed.isNotEmpty() }
                .mapNotNull { dto ->
                    val resolved = dto.url_resolved.ifBlank { dto.url }.trim()
                    if (resolved.isBlank() || dto.name.isBlank()) return@mapNotNull null
                    if (!resolved.startsWith("http://") && !resolved.startsWith("https://")) return@mapNotNull null
                    RadioStation(
                        id = dto.stationuuid.ifBlank { resolved },
                        name = dto.name.trim(),
                        streamUrl = resolved,
                        faviconUrl = dto.favicon.trim(),
                        country = dto.country.trim().ifBlank { "Global" },
                        countryCode = dto.countrycode.trim(),
                        tags = dto.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).joinToString(" • "),
                        language = dto.language.trim(),
                        codec = dto.codec.trim().ifBlank { "STREAM" }.uppercase(),
                        bitrate = dto.bitrate,
                        clicks = dto.clickcount,
                        isCustomUrl = false
                    )
                }
                .distinctBy { it.streamUrl }

            Result.success(stations)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun catchRandomStation(category: RadioCategory): Result<RadioStation> {
        val listResult = fetchStations(category = category, searchQuery = "", limit = 50)
        return listResult.mapCatching { list ->
            if (list.isEmpty()) throw IOException("No active stations found for ${category.label}")
            list.random()
        }
    }

    suspend fun registerPlayClick(stationId: String) = withContext(Dispatchers.IO) {
        if (stationId.startsWith("custom_")) return@withContext
        runCatching {
            val url = "${mirrors.first()}/json/url/${URLEncoder.encode(stationId, "UTF-8")}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "WaveCatchRadio/1.0")
                .build()
            client.newCall(req).execute().close()
        }
    }

    private fun executeWithMirrorFallback(path: String): List<RadioStationDto> {
        var lastError: Exception? = null
        for (mirror in mirrors) {
            try {
                val request = Request.Builder()
                    .url("$mirror$path")
                    .header("User-Agent", "WaveCatchRadio/1.0")
                    .header("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Radio directory error (${response.code})")
                    }
                    val body = response.body?.string() ?: throw IOException("Empty response")
                    return listAdapter.fromJson(body) ?: emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Unable to reach radio directory")
    }
}
