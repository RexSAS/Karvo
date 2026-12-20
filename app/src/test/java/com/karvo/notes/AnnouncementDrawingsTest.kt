package com.karvo.notes

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AnnouncementDrawingsTest {
    private val site = mutableMapOf<String, ByteArray>()
    private val asked = java.util.Collections.synchronizedList(mutableListOf<String>())
    private val server = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))

    init {
        thread(isDaemon = true) {
            while (true) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                socket.use { s ->
                    val lines = s.getInputStream().bufferedReader()
                    val path = lines.readLine().split(' ')[1]
                    while (lines.readLine().isNotEmpty()) Unit
                    asked += path
                    val body = site[path]
                    s.getOutputStream().apply {
                        write("HTTP/1.1 ${if (body == null) "404 Not Found" else "200 OK"}\r\nContent-Length: ${body?.size ?: 0}\r\nConnection: close\r\n\r\n".toByteArray())
                        body?.let(::write); flush()
                    }
                }
            }
        }
    }

    @After fun stop() = server.close()

    private fun png(side: Int) = ByteArrayOutputStream().also { Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    private fun news(vararg kevins: String) {
        site["/announcements.json"] = kevins.joinToString(",", "[", "]") { """{"id":"$it","text":{"en":"x"},"kevin":"$it"}""" }.toByteArray()
    }

    @Test fun drawingsAreDownloadedOnceKeptWhileUsedAndCheckedFirst() = runBlocking {
        val news = Announcements(ApplicationProvider.getApplicationContext<Context>(), "http://127.0.0.1:${server.localPort}/announcements.json", "4.1")
        site["/kevin/easter.png"] = png(60)
        site["/kevin/broken.png"] = "not a picture".toByteArray()
        site["/kevin/huge.png"] = png(1201)
        site["/kevin/heavy.png"] = png(60) + ByteArray(1_000_000)
        news("easter", "missing", "broken", "huge", "heavy", "sleepy")
        news.check()
        assertEquals(60, news.drawing("easter")?.width)
        for (bad in listOf("missing", "broken", "huge", "heavy")) assertNull(bad, news.drawing(bad))
        assertEquals(0, asked.count { it.contains("sleepy") })

        news.check()
        assertEquals(1, asked.count { it == "/kevin/easter.png" })

        site.remove("/announcements.json") // offline: everything stays
        news.check()
        assertNotNull(news.drawing("easter"))

        news("sleepy")
        news.check()
        assertNull(news.drawing("easter"))
    }
}
