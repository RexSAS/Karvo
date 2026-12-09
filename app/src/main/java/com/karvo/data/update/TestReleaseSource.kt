package com.karvo.data.update

import com.karvo.domain.AppVersion
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Karvo Test (debug builds) only: the latest test build served by scripts/test-update.sh from the dev computer.
 * [baseUrl]version.txt holds "<build stamp in epoch minutes> <apk size>"; the APK is [baseUrl]karvo-test.apk.
 */
class TestReleaseSource(
    private val baseUrl: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ReleaseSource {
    override suspend fun latestRelease(): ReleaseInfo? = withContext(io) {
        try {
            val connection = URL(baseUrl + "version.txt").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val (stamp, size) = connection.inputStream.bufferedReader().use { it.readText() }.trim().split(' ').map { it.toLong() }
                ReleaseInfo(
                    version = AppVersion(listOf(stamp.toInt())),
                    title = "Karvo Test",
                    notes = "Test build of ${Instant.ofEpochSecond(stamp * 60)}",
                    apkUrl = baseUrl + "karvo-test.apk",
                    apkSize = size,
                )
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
