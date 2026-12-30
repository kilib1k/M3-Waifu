package com.m3waifu.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface WsEvent {
    /** Channel subscription succeeded; realtime events will now be delivered. */
    data class Subscribed(val channel: String) : WsEvent

    /** A complete chat message (`client-message`), e.g. the robot reply. */
    data class Message(val channel: String, val message: ChatMessage) : WsEvent

    /** A partial update for an existing message (`client-update`). */
    data class Update(val channel: String, val message: ChatMessage) : WsEvent

    /** Connection dropped or failed; the flow will retry automatically. */
    data class Disconnected(val reason: String?) : WsEvent

    /** Non-fatal protocol error reported by the server. */
    data class Error(val message: String) : WsEvent
}

/**
 * Realtime client for the workbunny (Pusher-like) WebSocket used by Hi Waifu.
 *
 * Protocol (verified against the live API):
 *  1. connect to [ApiClient.WS_URL] → `pusher:connection_established` with `socket_id`
 *  2. signed POST `/subscribe/auth` {channel_name, socket_id} → `{auth: "workbunny:<sig>"}`
 *  3. send `pusher:subscribe` {auth, channel, channel_data}
 *  4. receive `client-message` / `client-update` events on the private channel
 *  5. ping every 25 s with `{"event":"pusher:ping","data":{}}`
 *
 * [channelFlow] returns a cold flow that keeps the connection alive (with automatic reconnect)
 * for as long as it is collected. Cancelling the collection closes the socket.
 */
class WsClient(private val okHttp: OkHttpClient, private val api: ApiClient) {

    private val json: Json get() = api.json

    fun channelFlow(channel: String): Flow<WsEvent> = callbackFlow {
        val job = launch(Dispatchers.IO) {
            var attempt = 0
            while (currentCoroutineContext().isActive) {
                try {
                    connectAndRead(channel) { event -> trySend(event) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    trySend(WsEvent.Disconnected(e.message))
                }
                attempt++
                val waitMs = when {
                    attempt <= 1 -> 800L
                    attempt == 2 -> 2_000L
                    attempt == 3 -> 5_000L
                    else -> 10_000L
                }
                delay(waitMs)
            }
        }
        awaitClose { job.cancel() }
    }

    private sealed interface Frame {
        data object Open : Frame
        data class Text(val text: String) : Frame
        data class Failure(val reason: String?) : Frame
        data object Closed : Frame
    }

    private suspend fun connectAndRead(channel: String, emit: (WsEvent) -> Unit) {
        val frames = Channel<Frame>(Channel.UNLIMITED)
        val request = Request.Builder()
            .url(ApiClient.WS_URL)
            .header("Origin", "https://www.hiwaifu.com")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            )
            .build()
        val ws = okHttp.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                frames.trySend(Frame.Open)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                frames.trySend(Frame.Text(text))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                frames.trySend(Frame.Closed)
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                frames.trySend(Frame.Closed)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                frames.trySend(Frame.Failure(t.message))
            }
        })

        try {
            coroutineScope {
                val pingJob = launch {
                    while (isActive) {
                        delay(25_000L)
                        ws.send("""{"event":"pusher:ping","data":{}}""")
                    }
                }
                try {
                    for (frame in frames) {
                        when (frame) {
                            is Frame.Failure -> throw IOException(frame.reason ?: "WebSocket failure")
                            is Frame.Closed -> break
                            is Frame.Open -> Unit
                            is Frame.Text -> {
                                val root = runCatching { json.parseToJsonElement(frame.text) as? JsonObject }
                                    .getOrNull() ?: continue
                                val eventName = root["event"].asString() ?: continue
                                val data = parseData(root["data"])
                                when (eventName) {
                                    "pusher:connection_established" -> {
                                        val socketId = data?.get("socket_id").asString().orEmpty()
                                        if (socketId.isNotEmpty()) {
                                            subscribe(ws, channel, socketId)
                                        }
                                    }

                                    "pusher_internal:subscription_succeeded" -> emit(WsEvent.Subscribed(channel))
                                    "pusher:pong" -> Unit
                                    "pusher:ping" -> ws.send("""{"event":"pusher:pong","data":{}}""")
                                    "pusher:error" -> emit(WsEvent.Error(data?.toString() ?: "WebSocket error"))
                                    "client-message", "client-update" -> {
                                        if (data == null) continue
                                        val msg = runCatching {
                                            json.decodeFromJsonElement(ChatMessage.serializer(), data)
                                        }.getOrNull() ?: continue
                                        if (eventName == "client-update") {
                                            emit(WsEvent.Update(channel, msg))
                                        } else {
                                            emit(WsEvent.Message(channel, msg))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    pingJob.cancel()
                }
            }
        } finally {
            runCatching { ws.cancel() }
            frames.close()
        }
    }

    private suspend fun subscribe(ws: WebSocket, channel: String, socketId: String) {
        val authResp = api.subscribeAuth(channel, socketId)
        val authObj = authResp.data?.obj
        val authKey = authObj?.get("auth").asString()
        if (authResp.status != 200 || authKey.isNullOrBlank()) {
            throw IOException("Не удалось авторизовать канал (${authResp.status})")
        }
        val channelData = authObj?.get("channel_data") ?: JsonArray(emptyList())
        val payload = buildJsonObject {
            put("event", "pusher:subscribe")
            put(
                "data",
                buildJsonObject {
                    put("auth", authKey)
                    put("channel", channel)
                    put("channel_data", channelData)
                },
            )
        }
        ws.send(payload.toString())
    }

    /** `data` may be either a JSON object or a JSON-encoded string containing an object. */
    private fun parseData(element: kotlinx.serialization.json.JsonElement?): JsonObject? {
        if (element == null) return null
        if (element is JsonObject) return element
        if (element is JsonPrimitive && element.isString) {
            val raw = element.content
            if (raw.isBlank()) return null
            return runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        }
        return null
    }
}
