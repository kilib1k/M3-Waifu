package com.m3waifu.app.ui.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.m3waifu.app.data.ChatMessage
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.ModelInfo
import com.m3waifu.app.data.SessionInfo
import com.m3waifu.app.data.UserCharacter
import com.m3waifu.app.data.WsClient
import com.m3waifu.app.data.WsEvent
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MarkupText
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.formatClock
import com.m3waifu.app.ui.components.parseSendTime
import com.m3waifu.app.ui.components.readImageBytes
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive

data class ChatUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val pendingText: String? = null,
    val pendingImageUrl: String? = null,
    val sending: Boolean = false,
    val awaitingReply: Boolean = false,
    val hasMore: Boolean = false,
    val loadingOlder: Boolean = false,
    val title: String = "Чат",
    val robotAvatar: String = "",
    val robotId: Long = 0,
    val modelId: Int = 0,
    val modelName: String = "",
    val personaId: Long = 0,
    val personaName: String = "",
    val personaAvatar: String = "",
    val personas: List<UserCharacter> = emptyList(),
    val loadingPersonas: Boolean = false,
    val switchingPersona: Boolean = false,
    val freeModels: List<ModelInfo> = emptyList(),
    val loadingModels: Boolean = false,
    val switchingModel: Boolean = false,
    val uploadingPhoto: Boolean = false,
    val attachedImageUrl: String? = null,
    val uploadingPersonaAvatar: Boolean = false,
    val resettingChat: Boolean = false,
    val wsConnected: Boolean = false,
    /** Opening message configured by the character's author. */
    val greeting: String = "",
)

sealed interface ChatEvent {
    data class ShowMessage(val text: String) : ChatEvent
    data class RestoreDraft(val text: String) : ChatEvent
}

class ChatViewModel(
    private val repo: HiWaifuRepository,
    private val ws: WsClient,
    private val sessionId: Long,
    private val initialChatId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

    private val _events = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ChatEvent> = _events

    private val channel = "private-chat-$sessionId"
    private var pollJob: Job? = null

    private companion object {
        /** Negative id used for the locally rendered opening greeting; server messages have positive ids. */
        const val LOCAL_GREETING_ID = -1L
    }

    /** Chat id can change on the server (e.g. after switching persona), so it is tracked here. */
    private var activeChatId: String = initialChatId

    init {
        load()
        observeRealtime()
    }

    // ------------------------------------------------------------ loading

    fun load(showSpinner: Boolean = true) {
        _state.update {
            if (showSpinner) it.copy(loading = true, error = null) else it.copy(error = null)
        }
        viewModelScope.launch {
            val info = runCatching { repo.sessionInfo(sessionId) }.getOrNull()
            if (info != null) applySessionInfo(info)
            val histResult = runCatching { repo.history(sessionId, activeChatId) }
            histResult.onSuccess { h ->
                val known = _state.value
                // The opening greeting is stored as the first history message; only look it up
                // when the whole history fits into this first page.
                val greeting = if (h.has_more) "" else resolveGreeting(info, known.greeting)
                _state.update { st ->
                    val merged = mergeMessages(st.messages, h.chat_record)
                    st.copy(
                        loading = false,
                        error = null,
                        greeting = greeting.ifBlank { st.greeting },
                        messages = withGreeting(merged, greeting, firstPageComplete = !h.has_more),
                        hasMore = h.has_more && st.messages.isEmpty(),
                    )
                }
            }.onFailure { e ->
                val msg = e.message ?: "Не удалось загрузить историю чата"
                _state.update {
                    if (it.messages.isEmpty()) it.copy(loading = false, error = msg) else it.copy(loading = false)
                }
                if (_state.value.messages.isNotEmpty()) {
                    _events.emit(ChatEvent.ShowMessage(msg))
                }
            }
        }
    }

    /** Applies fresh session info and returns true when the server chat id has changed. */
    private fun applySessionInfo(info: SessionInfo): Boolean {
        var chatChanged = false
        if (info.chat_id.isNotBlank() && info.chat_id != activeChatId) {
            activeChatId = info.chat_id
            chatChanged = true
        }
        val robot = info.chat_robot?.robot_info
        _state.update { st ->
            st.copy(
                title = info.session_name.takeIf { it.isNotBlank() }
                    ?: robot?.robot_name?.takeIf { it.isNotBlank() }
                    ?: st.title,
                robotAvatar = robot?.avatar?.takeIf { it.isNotBlank() } ?: st.robotAvatar,
                robotId = robot?.robots_id?.takeIf { it > 0 } ?: info.dst_id.takeIf { it > 0 } ?: st.robotId,
                modelId = info.model_id.takeIf { it > 0 } ?: st.modelId,
                modelName = info.model_info?.name?.takeIf { it.isNotBlank() }
                    ?: info.model_name.takeIf { it.isNotBlank() }
                    ?: st.modelName,
                personaId = info.user_character_id,
                personaName = info.user_character_name,
                personaAvatar = info.user_character_avatar,
                greeting = robot?.greeting?.trim()?.takeIf { it.isNotEmpty() } ?: st.greeting,
                messages = if (chatChanged) emptyList() else st.messages,
                hasMore = if (chatChanged) false else st.hasMore,
            )
        }
        return chatChanged
    }

    /** Greeting configured by the character's author, fetched from the session or the robot card. */
    private suspend fun resolveGreeting(info: SessionInfo?, known: String): String {
        info?.chat_robot?.robot_info?.greeting?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        known.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val rid = info?.chat_robot?.robot_info?.robots_id?.takeIf { it > 0L }
            ?: info?.dst_id?.takeIf { it > 0L }
            ?: _state.value.robotId
        if (rid <= 0L) return ""
        return runCatching { repo.robotDetail(rid).greeting.trim() }.getOrDefault("")
    }

    /** The greeting is rendered locally (negative id) because the server does not recreate it after a reset. */
    private fun greetingMessage(text: String) = ChatMessage(
        id = LOCAL_GREETING_ID,
        session_id = sessionId,
        chat_id = activeChatId,
        type = 1,
        content_type = 1,
        content = text,
    )

    /**
     * Shows the author's greeting above a chat that does not contain it in the server history:
     * an empty chat, or a chat whose oldest message is the user's (this is how a history cleared
     * by «Новый чат» looks like). Nothing is added when the first page is not the start of the
     * history or when the server history already opens with a character message.
     */
    private fun withGreeting(
        messages: List<ChatMessage>,
        greeting: String,
        firstPageComplete: Boolean,
    ): List<ChatMessage> {
        val base = messages.filter { it.id != LOCAL_GREETING_ID }
        val text = greeting.trim()
        if (text.isEmpty() || !firstPageComplete) return base
        val serverMessages = base.filter { it.id > 0L }
        val oldest = serverMessages.minByOrNull { it.id }
        val needGreeting = oldest == null || oldest.isFromUser
        return if (needGreeting) listOf(greetingMessage(text)) + base else base
    }

    // ------------------------------------------------------------ realtime

    private fun observeRealtime() {
        viewModelScope.launch {
            ws.channelFlow(channel).collect { event ->
                when (event) {
                    is WsEvent.Subscribed -> if (event.channel == channel) {
                        _state.update { it.copy(wsConnected = true) }
                    }

                    is WsEvent.Disconnected -> _state.update { it.copy(wsConnected = false) }

                    is WsEvent.Message -> if (event.channel == channel) onRealtimeMessage(event.message)

                    is WsEvent.Update -> if (event.channel == channel) onRealtimeUpdate(event.message)

                    is WsEvent.Error -> Unit
                }
            }
        }
    }

    private fun onRealtimeMessage(msg: ChatMessage) {
        if (msg.chat_id.isNotBlank() && msg.chat_id != activeChatId) return
        if (msg.id <= 0L) return
        when (msg.type) {
            1 -> {
                _state.update { st ->
                    st.copy(messages = mergeMessages(st.messages, listOf(msg)), awaitingReply = false)
                }
                stopPolling()
            }

            2 -> _state.update { st ->
                st.copy(messages = mergeMessages(st.messages, listOf(msg)))
            }
        }
    }

    private fun onRealtimeUpdate(msg: ChatMessage) {
        if (msg.chat_id.isNotBlank() && msg.chat_id != activeChatId) return
        if (msg.id <= 0L || msg.content.isBlank()) return
        _state.update { st ->
            val idx = st.messages.indexOfFirst { it.id == msg.id }
            if (idx < 0 || st.messages[idx].type != 1) st
            else {
                // Streaming-style partial update: refresh content without touching reply state.
                val copy = st.messages.toMutableList()
                copy[idx] = copy[idx].copy(content = msg.content)
                st.copy(messages = copy)
            }
        }
    }

    // ------------------------------------------------------------ sending

    /** Sends a text message, optionally with the photo that is currently attached. */
    fun send(raw: String) {
        val st = _state.value
        if (st.uploadingPhoto) {
            _events.tryEmit(ChatEvent.ShowMessage("Дождитесь окончания загрузки фото"))
            return
        }
        val content = raw.trim()
        val image = st.attachedImageUrl
        if (content.isEmpty() && image == null) return
        if (st.sending) return
        if (st.awaitingReply) {
            if (raw.isNotEmpty()) _events.tryEmit(ChatEvent.RestoreDraft(raw))
            _events.tryEmit(ChatEvent.ShowMessage("Персонаж ещё печатает — дождитесь ответа"))
            return
        }
        if (st.resettingChat) return
        _state.update { it.copy(attachedImageUrl = null) }
        beginSend(content, image, rawForRestore = raw.takeIf { content.isNotEmpty() }, restoreImage = image)
    }

    /** Lets the character continue the scene on its own (sends an empty turn). */
    fun skip() {
        val st = _state.value
        if (st.sending) return
        if (st.awaitingReply) {
            _events.tryEmit(ChatEvent.ShowMessage("Персонаж ещё печатает — дождитесь ответа"))
            return
        }
        if (st.uploadingPhoto || st.resettingChat) return
        beginSend(content = "", imageUrl = null, rawForRestore = null, restoreImage = null)
    }

    private fun beginSend(
        content: String,
        imageUrl: String?,
        rawForRestore: String?,
        restoreImage: String?,
    ) {
        _state.update {
            it.copy(
                sending = true,
                pendingText = content.takeIf { c -> c.isNotEmpty() },
                pendingImageUrl = imageUrl,
            )
        }
        viewModelScope.launch {
            // Refresh the session first: the chat id / persona may have changed on the server.
            val info = runCatching { repo.sessionInfo(sessionId) }.getOrNull()
            if (info != null) applySessionInfo(info)
            val chat = activeChatId
            runCatching { repo.sendMessage(sessionId, chat, content, imageUrl) }
                .onSuccess { res ->
                    val now = System.currentTimeMillis() / 1000L
                    val userMsg = ChatMessage(
                        id = res.id,
                        session_id = sessionId,
                        chat_id = chat,
                        type = 2,
                        src_id = 0,
                        content = content,
                        content_type = if (!imageUrl.isNullOrBlank()) 2 else 1,
                        image_url = imageUrl?.takeIf { it.isNotBlank() }?.let { JsonPrimitive(it) },
                        tag = res.tag,
                        send_time = JsonPrimitive(now),
                    )
                    _state.update { s ->
                        s.copy(
                            sending = false,
                            pendingText = null,
                            pendingImageUrl = null,
                            awaitingReply = true,
                            messages = mergeMessages(s.messages, listOf(userMsg)),
                        )
                    }
                    // The websocket usually delivers the reply in ~2-4 s; polling is a safety net.
                    startPolling()
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            sending = false,
                            pendingText = null,
                            pendingImageUrl = null,
                            attachedImageUrl = restoreImage?.takeIf { url -> it.attachedImageUrl == null } ?: it.attachedImageUrl,
                        )
                    }
                    if (!rawForRestore.isNullOrEmpty()) _events.emit(ChatEvent.RestoreDraft(rawForRestore))
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось отправить сообщение"))
                }
        }
    }

    // ------------------------------------------------------------ photo attachment

    fun attachPhoto(bytes: ByteArray, mime: String) {
        if (_state.value.uploadingPhoto) return
        _state.update { it.copy(uploadingPhoto = true) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "chat") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingPhoto = false, attachedImageUrl = url) }
                }
                .onFailure { e ->
                    _state.update { it.copy(uploadingPhoto = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось загрузить фото"))
                }
        }
    }

    fun removeAttachment() {
        _state.update { it.copy(attachedImageUrl = null) }
    }

    // ------------------------------------------------------------ new chat (reset)

    /**
     * «Новый чат»: removes the conversation but keeps the character's opening greeting in the
     * server history (like the original app). Because the greeting message stays on the server,
     * it is shown in every client and remains in the model context; nothing is generated, and
     * the character answers only after the user's first message (or «Пропустить ход»).
     * If the history has no server-side greeting (e.g. wiped earlier from another client), the
     * configured greeting is shown locally as a fallback.
     */
    fun startNewChat() {
        val st = _state.value
        if (st.resettingChat || st.sending || st.awaitingReply) return
        _state.update { it.copy(resettingChat = true, attachedImageUrl = null) }
        viewModelScope.launch {
            runCatching {
                val info = repo.sessionInfo(sessionId)
                val chat = info.chat_id.ifBlank { activeChatId }
                val kept = repo.resetHistory(sessionId, chat)
                info to kept
            }.onSuccess { (info, kept) ->
                applySessionInfo(info)
                stopPolling()
                val greeting = resolveGreeting(info, _state.value.greeting)
                _state.update {
                    it.copy(
                        resettingChat = false,
                        greeting = greeting.ifBlank { it.greeting },
                        messages = withGreeting(kept, greeting, firstPageComplete = true),
                        pendingText = null,
                        pendingImageUrl = null,
                        awaitingReply = false,
                        sending = false,
                        hasMore = false,
                        error = null,
                    )
                }
                _events.emit(ChatEvent.ShowMessage("Чат начат заново"))
            }.onFailure { e ->
                _state.update { it.copy(resettingChat = false) }
                _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось начать новый чат"))
            }
        }
    }

    // ------------------------------------------------------------ model picker (free models only)

    fun loadModels(force: Boolean = false) {
        if (_state.value.loadingModels) return
        if (!force && _state.value.freeModels.isNotEmpty()) return
        _state.update { it.copy(loadingModels = true) }
        viewModelScope.launch {
            runCatching { repo.freeModels() }
                .onSuccess { list ->
                    _state.update { it.copy(loadingModels = false, freeModels = list.sortedBy { m -> m.name.lowercase() }) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingModels = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось загрузить список моделей"))
                }
        }
    }

    fun selectModel(model: ModelInfo) {
        if (_state.value.switchingModel) return
        _state.update { it.copy(switchingModel = true) }
        viewModelScope.launch {
            runCatching { repo.setSessionModel(sessionId, model.model_id) }
                .onSuccess {
                    _state.update { it.copy(switchingModel = false, modelId = model.model_id, modelName = model.name) }
                    _events.emit(ChatEvent.ShowMessage("Модель изменена: ${model.name}"))
                }
                .onFailure { e ->
                    _state.update { it.copy(switchingModel = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось выбрать модель"))
                }
        }
    }

    // ------------------------------------------------------------ personas

    fun loadPersonas() {
        if (_state.value.loadingPersonas) return
        _state.update { it.copy(loadingPersonas = true) }
        viewModelScope.launch {
            runCatching { repo.personas(1, 50) }
                .onSuccess { list ->
                    _state.update { it.copy(loadingPersonas = false, personas = list) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingPersonas = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось загрузить персон"))
                }
        }
    }

    fun selectPersona(id: Long) {
        if (_state.value.switchingPersona) return
        _state.update { it.copy(switchingPersona = true) }
        viewModelScope.launch {
            runCatching { repo.setSessionPersona(sessionId, id) }
                .onSuccess {
                    _state.update { it.copy(switchingPersona = false) }
                    _events.emit(ChatEvent.ShowMessage(if (id == 0L) "Персона отключена" else "Персона выбрана"))
                    load(showSpinner = false)
                }
                .onFailure { e ->
                    _state.update { it.copy(switchingPersona = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось выбрать персону"))
                }
        }
    }

    fun createPersona(name: String, avatar: String, description: String, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.createPersona(name, avatar, description) }
                .onSuccess {
                    onDone(true, null)
                    _events.emit(ChatEvent.ShowMessage("Персона создана"))
                    loadPersonas()
                }
                .onFailure { e -> onDone(false, e.message ?: "Не удалось создать персону") }
        }
    }

    fun updatePersona(id: Long, name: String, avatar: String, description: String, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.updatePersona(id, name, avatar, description) }
                .onSuccess {
                    onDone(true, null)
                    _events.emit(ChatEvent.ShowMessage("Персона сохранена"))
                    loadPersonas()
                    if (_state.value.personaId == id) load(showSpinner = false)
                }
                .onFailure { e -> onDone(false, e.message ?: "Не удалось сохранить персону") }
        }
    }

    fun deletePersona(id: Long, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.deletePersona(id) }
                .onSuccess {
                    onDone(true, null)
                    _events.emit(ChatEvent.ShowMessage("Персона удалена"))
                    loadPersonas()
                    if (_state.value.personaId == id) load(showSpinner = false)
                }
                .onFailure { e -> onDone(false, e.message ?: "Не удалось удалить персону") }
        }
    }

    fun uploadPersonaAvatar(bytes: ByteArray, mime: String, onDone: (String) -> Unit) {
        if (_state.value.uploadingPersonaAvatar) return
        _state.update { it.copy(uploadingPersonaAvatar = true) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "avatar") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingPersonaAvatar = false) }
                    onDone(url)
                }
                .onFailure { e ->
                    _state.update { it.copy(uploadingPersonaAvatar = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось загрузить аватар"))
                }
        }
    }

    // ------------------------------------------------------------ polling

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            var attempts = 0
            while (isActive) {
                delay(2_500L)
                if (!_state.value.awaitingReply) break
                val knownIds = _state.value.messages.map { it.id }.toHashSet()
                val greeting = _state.value.greeting.trim()
                val res = runCatching { repo.history(sessionId, activeChatId) }.getOrNull()
                if (res != null) {
                    // The opening greeting (if the server re-added it) is not a reply to wait for.
                    val newRobot = res.chat_record.filter {
                        it.type == 1 && it.id !in knownIds && (greeting.isEmpty() || it.content.trim() != greeting)
                    }
                    _state.update { s -> s.copy(messages = mergeMessages(s.messages, res.chat_record)) }
                    if (newRobot.isNotEmpty()) {
                        _state.update { it.copy(awaitingReply = false) }
                        break
                    }
                }
                attempts++
                if (attempts >= 28) {
                    _state.update { it.copy(awaitingReply = false) }
                    _events.emit(
                        ChatEvent.ShowMessage("Ответ не пришёл за отведённое время. Проверьте соединение и попробуйте снова."),
                    )
                    break
                }
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    // ------------------------------------------------------------ older messages

    fun loadOlder() {
        val st = _state.value
        if (st.loadingOlder || !st.hasMore || st.messages.isEmpty()) return
        // The local greeting has a negative id and is not a server cursor.
        val oldest = st.messages.minOfOrNull { it.id }?.takeIf { it > 0L } ?: return
        _state.update { it.copy(loadingOlder = true) }
        viewModelScope.launch {
            runCatching { repo.history(sessionId, activeChatId, lastId = oldest) }
                .onSuccess { h ->
                    _state.update { s ->
                        val merged = mergeMessages(s.messages, h.chat_record)
                        val added = merged.size - s.messages.size
                        s.copy(
                            loadingOlder = false,
                            messages = merged,
                            hasMore = h.has_more && added > 0,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingOlder = false) }
                    _events.emit(ChatEvent.ShowMessage(e.message ?: "Не удалось загрузить историю"))
                }
        }
    }

    private fun mergeMessages(existing: List<ChatMessage>, incoming: List<ChatMessage>): List<ChatMessage> {
        if (incoming.isEmpty()) return existing
        // If the server history already carries the greeting as a real message, drop the local copy.
        val greeting = _state.value.greeting.trim()
        val serverHasGreeting = greeting.isNotEmpty() && incoming.any { m ->
            m.id > 0L && m.type == 1 && m.content.trim() == greeting
        }
        val base = if (serverHasGreeting) existing.filter { it.id != LOCAL_GREETING_ID } else existing
        val map = LinkedHashMap<Long, ChatMessage>()
        base.forEach { map[it.id] = it }
        for (m in incoming) {
            if (m.id <= 0L) continue
            val old = map[m.id]
            if (old == null) {
                map[m.id] = m
            } else {
                map[m.id] = old.copy(
                    content = if (m.content.isNotBlank()) m.content else old.content,
                    content_type = if (m.content_type != 0) m.content_type else old.content_type,
                    translate_content = m.translate_content.ifBlank { old.translate_content },
                    image_url = m.image_url ?: old.image_url,
                    send_time = m.send_time ?: old.send_time,
                    tag = if (m.tag != 0L) m.tag else old.tag,
                    has_sensitive = m.has_sensitive || old.has_sensitive,
                    uuid = m.uuid.ifBlank { old.uuid },
                    src_id = if (m.src_id != 0L) m.src_id else old.src_id,
                    type = if (m.type != 0) m.type else old.type,
                    chat_id = m.chat_id.ifBlank { old.chat_id },
                )
            }
        }
        return map.values.sortedBy { it.id }
    }

    override fun onCleared() {
        super.onCleared()
        pollJob?.cancel()
    }
}

// ---------------------------------------------------------------- screen

private data class PersonaEditorRequest(val existing: UserCharacter?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    sessionId: Long,
    chatId: String,
    onBack: () -> Unit,
    onOpenRobot: (Long) -> Unit,
) {
    val vm: ChatViewModel = rememberContainerVm(key = "chat_${sessionId}_$chatId") {
        ChatViewModel(it.repo, it.ws, sessionId, chatId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var draft by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var didInitialScroll by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showNewChatConfirm by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showPersonaPicker by remember { mutableStateOf(false) }
    var personaEditor by remember { mutableStateOf<PersonaEditorRequest?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Не удалось прочитать изображение")
                } else {
                    vm.attachPhoto(data.first, data.second)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { ev ->
            when (ev) {
                is ChatEvent.RestoreDraft -> draft = TextFieldValue(ev.text, TextRange(ev.text.length))
                is ChatEvent.ShowMessage -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(ev.text)
                }
            }
        }
    }

    val visibleMessages = remember(state.messages) {
        state.messages.filter { m -> !(m.isFromUser && m.content.isBlank() && m.imageUrl() == null) }
    }
    val hasPending = state.pendingText != null || state.pendingImageUrl != null
    val lastIndex = visibleMessages.size +
        (if (hasPending) 1 else 0) +
        (if (state.awaitingReply) 1 else 0) // index 0 is the "older messages" header

    LaunchedEffect(lastIndex, state.loading) {
        if (state.loading) return@LaunchedEffect
        if (lastIndex < 0) return@LaunchedEffect
        if (!didInitialScroll) {
            if (visibleMessages.isNotEmpty() || state.awaitingReply) {
                listState.scrollToItem(lastIndex)
                didInitialScroll = true
            }
        } else {
            listState.animateScrollToItem(lastIndex)
        }
    }

    val colors = MaterialTheme.colorScheme
    val typingSubtitle = when {
        state.resettingChat -> "начинаю новый чат…"
        state.awaitingReply -> "печатает…"
        state.modelName.isNotBlank() -> {
            val persona = state.personaName.takeIf { it.isNotBlank() }?.let { " · вы: $it" }.orEmpty()
            "Модель: ${state.modelName}$persona"
        }
        state.personaName.isNotBlank() -> "Вы: ${state.personaName}"
        else -> ""
    }

    val insertRp: () -> Unit = {
        val text = draft.text
        val start = draft.selection.start.coerceIn(0, text.length)
        val end = draft.selection.end.coerceIn(0, text.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val updated = text.replaceRange(from, to, "** ")
        draft = TextFieldValue(updated, TextRange(from + 3))
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.surface,
        topBar = {
            TopAppBar(
                title = {
                    val canOpenRobot = state.robotId > 0L
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = canOpenRobot) { onOpenRobot(state.robotId) }
                            .padding(end = 8.dp),
                    ) {
                        Avatar(url = state.robotAvatar, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f, fill = false)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (typingSubtitle.isNotBlank()) {
                                Text(
                                    text = typingSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.awaitingReply) colors.primary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (canOpenRobot) {
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Карточка персонажа",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Меню чата")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Новый чат") },
                                leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    showNewChatConfirm = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Выбрать модель (бесплатные)") },
                                leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    vm.loadModels()
                                    showModelPicker = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Персона (выбрать или создать)") },
                                leadingIcon = { Icon(Icons.Rounded.Face, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    vm.loadPersonas()
                                    showPersonaPicker = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Обновить чат") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    vm.load(showSpinner = false)
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    scrolledContainerColor = colors.surfaceContainer,
                ),
            )
        },
        bottomBar = {
            Surface(color = colors.surfaceContainer, tonalElevation = 2.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    val attached = state.attachedImageUrl
                    if (attached != null || state.uploadingPhoto) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 8.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (attached != null) {
                                    AsyncImage(
                                        model = attached,
                                        contentDescription = "Прикреплённое фото",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    LoadingIndicator(modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (state.uploadingPhoto) "Загружаю фото…"
                                else "Фото прикреплено — добавьте подпись или отправьте",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (attached != null) {
                                IconButton(onClick = { vm.removeAttachment() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Убрать фото")
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !state.uploadingPhoto && !state.sending,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Прикрепить фото",
                                tint = if (!state.uploadingPhoto) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        }
                        IconButton(
                            onClick = insertRp,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Text(
                                text = "**",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.primary,
                            )
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Сообщение…") },
                            maxLines = 5,
                            shape = RoundedCornerShape(24.dp),
                            textStyle = MaterialTheme.typography.bodyLarge,
                        )
                        IconButton(
                            onClick = { vm.skip() },
                            enabled = !state.sending && !state.awaitingReply && !state.uploadingPhoto && !state.resettingChat,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Пропустить ход",
                                tint = if (!state.sending && !state.awaitingReply && !state.resettingChat) colors.primary
                                else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        }
                        FilledIconButton(
                            onClick = {
                                val text = draft.text.trim()
                                if ((text.isNotEmpty() || state.attachedImageUrl != null) &&
                                    !state.sending && !state.uploadingPhoto && !state.resettingChat
                                ) {
                                    draft = TextFieldValue("")
                                    vm.send(text)
                                }
                            },
                            enabled = (draft.text.isNotBlank() || state.attachedImageUrl != null) &&
                                !state.sending && !state.uploadingPhoto && !state.resettingChat,
                            modifier = Modifier.size(46.dp),
                            shape = CircleShape,
                        ) {
                            if (state.sending) {
                                LoadingIndicator(modifier = Modifier.size(20.dp), color = LocalContentColor.current)
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = "Отправить")
                            }
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            when {
                state.loading && state.messages.isEmpty() -> LoadingBox(Modifier.fillMaxSize())

                state.resettingChat && state.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator(modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Начинаю новый чат…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                state.error != null && state.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MessageState(
                        icon = Icons.Rounded.CloudOff,
                        title = "Не удалось открыть чат",
                        subtitle = state.error,
                        actionText = "Повторить",
                        onAction = { vm.load() },
                        primaryAction = true,
                    )
                }

                visibleMessages.isEmpty() && !state.awaitingReply && state.error == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "В этом чате пока нет сообщений.\nНапишите первым или нажмите «Пропустить ход».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "older") {
                        OlderMessagesHeader(
                            loadingOlder = state.loadingOlder,
                            hasMore = state.hasMore,
                            onLoadOlder = { vm.loadOlder() },
                        )
                    }
                    items(visibleMessages, key = { it.id }) { msg ->
                        MessageBubble(
                            msg = msg,
                            robotAvatar = state.robotAvatar,
                            onCopy = { text ->
                                clipboard.setText(AnnotatedString(text))
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    snackbar.showSnackbar("Сообщение скопировано")
                                }
                            },
                        )
                    }
                    if (hasPending) {
                        item(key = "pending") {
                            PendingBubble(text = state.pendingText, imageUrl = state.pendingImageUrl)
                        }
                    }
                    if (state.awaitingReply) {
                        item(key = "typing") { TypingBubble(robotAvatar = state.robotAvatar) }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- dialogs

    if (showNewChatConfirm) {
        AlertDialog(
            onDismissRequest = { showNewChatConfirm = false },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
            title = { Text("Начать новый чат?") },
            text = {
                Text(
                    "Текущая переписка с этим персонажем будет очищена, и чат начнётся заново с " +
                        "приветствия персонажа. Отменить это действие нельзя.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNewChatConfirm = false
                        vm.startNewChat()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Начать заново") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatConfirm = false }) { Text("Отмена") }
            },
        )
    }

    if (showModelPicker) {
        ModelPickerDialog(
            models = state.freeModels,
            currentId = state.modelId,
            loading = state.loadingModels,
            switching = state.switchingModel,
            onSelect = { model ->
                showModelPicker = false
                vm.selectModel(model)
            },
            onRetry = { vm.loadModels(force = true) },
            onDismiss = { showModelPicker = false },
        )
    }

    if (showPersonaPicker) {
        PersonaPickerDialog(
            state = state,
            onSelect = { id ->
                showPersonaPicker = false
                vm.selectPersona(id)
            },
            onCreate = {
                showPersonaPicker = false
                personaEditor = PersonaEditorRequest(existing = null)
            },
            onEdit = { persona ->
                showPersonaPicker = false
                personaEditor = PersonaEditorRequest(existing = persona)
            },
            onDismiss = { showPersonaPicker = false },
        )
    }

    personaEditor?.let { request ->
        PersonaEditorDialog(
            initial = request.existing,
            uploadingAvatar = state.uploadingPersonaAvatar,
            onPickAvatar = { bytes, mime, done -> vm.uploadPersonaAvatar(bytes, mime, done) },
            onSave = { name, avatar, description, done ->
                val existing = request.existing
                if (existing == null) vm.createPersona(name, avatar, description, done)
                else vm.updatePersona(existing.character_id, name, avatar, description, done)
            },
            onDelete = request.existing?.let { existing ->
                { done: (Boolean, String?) -> Unit -> vm.deletePersona(existing.character_id, done) }
            },
            onDismiss = { personaEditor = null },
        )
    }
}

// ---------------------------------------------------------------- dialogs

@Composable
private fun ModelPickerDialog(
    models: List<ModelInfo>,
    currentId: Int,
    loading: Boolean,
    switching: Boolean,
    onSelect: (ModelInfo) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!switching) onDismiss() },
        title = { Text("Модель ответа") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Показаны только бесплатные модели: они не тратят монеты и не требуют VIP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                when {
                    loading && models.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        contentAlignment = Alignment.Center,
                    ) { LoadingIndicator(modifier = Modifier.size(28.dp)) }

                    models.isEmpty() -> Column {
                        Text(
                            text = "Список моделей не загрузился.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onRetry) { Text("Повторить") }
                    }

                    else -> models.forEach { m ->
                        val selected = m.model_id == currentId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !switching) { onSelect(m) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = m.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (m.intro.isNotBlank()) {
                                    Text(
                                        text = m.intro,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !switching) { Text("Закрыть") }
        },
    )
}

@Composable
private fun PersonaPickerDialog(
    state: ChatUiState,
    onSelect: (Long) -> Unit,
    onCreate: () -> Unit,
    onEdit: (UserCharacter) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (!state.switchingPersona) onDismiss() },
        title = { Text("Ваша персона") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Персона — это то, кем персонаж видит вас в чате: имя, аватар и описание.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !state.switchingPersona) { onSelect(0L) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = state.personaId == 0L, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Avatar(url = null, size = 40.dp, fallbackIcon = Icons.Rounded.Person)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Без персоны", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Обычный пользователь",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                when {
                    state.loadingPersonas && state.personas.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                        contentAlignment = Alignment.Center,
                    ) { LoadingIndicator(modifier = Modifier.size(26.dp)) }

                    state.personas.isEmpty() -> Text(
                        text = "У вас пока нет персон. Создайте первую — она появится здесь и в других чатах.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )

                    else -> state.personas.forEach { persona ->
                        val selected = state.personaId == persona.character_id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.switchingPersona) { onSelect(persona.character_id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Avatar(url = persona.character_avatar, size = 40.dp, fallbackIcon = Icons.Rounded.Person)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = persona.character_name.ifBlank { "Без имени" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (persona.is_default == 1) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(shape = CircleShape, color = colors.secondaryContainer) {
                                            Text(
                                                text = "по умолчанию",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                if (persona.character_description.isNotBlank()) {
                                    Text(
                                        text = persona.character_description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(onClick = { onEdit(persona) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Редактировать персону", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                if (state.switchingPersona) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Применяю персону…",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !state.switchingPersona) { Text("Закрыть") }
        },
        dismissButton = {
            TextButton(onClick = onCreate) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Создать")
            }
        },
    )
}

@Composable
private fun PersonaEditorDialog(
    initial: UserCharacter?,
    uploadingAvatar: Boolean,
    onPickAvatar: (ByteArray, String, (String) -> Unit) -> Unit,
    onSave: (name: String, avatar: String, description: String, onDone: (Boolean, String?) -> Unit) -> Unit,
    onDelete: ((onDone: (Boolean, String?) -> Unit) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(initial) { mutableStateOf(initial?.character_name.orEmpty()) }
    var avatar by remember(initial) { mutableStateOf(initial?.character_avatar.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.character_description.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    error = "Не удалось прочитать изображение"
                } else {
                    error = null
                    onPickAvatar(data.first, data.second) { url -> avatar = url }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Новая персона" else "Редактирование персоны") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(url = avatar.takeIf { it.isNotBlank() }, size = 72.dp, fallbackIcon = Icons.Rounded.Person)
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !uploadingAvatar && !saving,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        if (uploadingAvatar) {
                            LoadingIndicator(modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Загрузка…")
                        } else {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Загрузить фото")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Имя персоны") },
                    placeholder = { Text("Например: Алекс") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Описание (необязательно)") },
                    placeholder = { Text("Кто вы: внешность, характер, отношение к персонажу…") },
                    minLines = 3,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                )
                error?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = colors.error)
                }
                if (onDelete != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { confirmDelete = true },
                        enabled = !saving,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    ) {
                        Text("Удалить персону")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val n = name.trim()
                    if (n.isEmpty()) {
                        error = "Введите имя персоны"
                    } else {
                        error = null
                        saving = true
                        onSave(n, avatar.trim(), description.trim()) { ok, err ->
                            saving = false
                            if (ok) onDismiss() else error = err ?: "Не удалось сохранить персону"
                        }
                    }
                },
                enabled = !saving && !uploadingAvatar,
            ) {
                if (saving) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Отмена") }
        },
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить персону?") },
            text = { Text("Персона «${initial?.character_name.orEmpty()}» будет удалена из вашего профиля.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        saving = true
                        onDelete { ok, err ->
                            saving = false
                            if (ok) onDismiss() else error = err ?: "Не удалось удалить персону"
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            },
        )
    }
}

// ---------------------------------------------------------------- message list pieces

@Composable
private fun OlderMessagesHeader(loadingOlder: Boolean, hasMore: Boolean, onLoadOlder: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loadingOlder -> LoadingIndicator(modifier = Modifier.size(28.dp))
            hasMore -> TextButton(onClick = onLoadOlder) { Text("Загрузить ещё") }
            else -> Spacer(Modifier.height(4.dp))
        }
    }
}

private val robotBubbleShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 20.dp,
    bottomStart = 6.dp,
)
private val userBubbleShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 6.dp,
    bottomStart = 20.dp,
)

@Composable
private fun MessageBubble(msg: ChatMessage, robotAvatar: String, onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isUser = msg.isFromUser
    val time = parseSendTime(msg.send_time)?.let { formatClock(it) }.orEmpty()
    val shape = if (isUser) userBubbleShape else robotBubbleShape
    val image = msg.imageUrl()
    // When the server has translated a robot message, show only the translation instead of the original.
    val translation = msg.translate_content.trim()
        .takeIf { !isUser && it.isNotBlank() && it != msg.content.trim() }
    val displayedText = translation ?: msg.content

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isUser) {
            Avatar(url = robotAvatar, size = 30.dp)
            Spacer(Modifier.width(6.dp))
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 304.dp),
        ) {
            Surface(
                modifier = Modifier.clip(shape),
                shape = shape,
                color = if (isUser) colors.primary else colors.surfaceContainerHigh,
                contentColor = if (isUser) colors.onPrimary else colors.onSurface,
            ) {
                Column(
                    modifier = Modifier
                        .combinedClickable(onClick = {}, onLongClick = { onCopy(displayedText) })
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    if (displayedText.isNotBlank()) {
                        if (isUser) {
                            Text(text = displayedText, style = MaterialTheme.typography.bodyLarge)
                        } else {
                            MarkupText(text = displayedText, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if (image != null) {
                        if (displayedText.isNotBlank()) Spacer(Modifier.height(6.dp))
                        AsyncImage(
                            model = image,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .widthIn(max = 240.dp)
                                .heightIn(max = 320.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                }
            }
            if (time.isNotEmpty()) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PendingBubble(text: String?, imageUrl: String?) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 304.dp)) {
            Surface(
                shape = userBubbleShape,
                color = colors.primary.copy(alpha = 0.72f),
                contentColor = colors.onPrimary,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Фото отправляется",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .widthIn(max = 220.dp)
                                .heightIn(max = 280.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                    if (!text.isNullOrBlank()) {
                        if (imageUrl != null) Spacer(Modifier.height(6.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
            Text(
                text = "отправляется…",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp),
            )
        }
    }
}

@Composable
private fun TypingBubble(robotAvatar: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        Avatar(url = robotAvatar, size = 30.dp)
        Spacer(Modifier.width(6.dp))
        Surface(shape = robotBubbleShape, color = colors.surfaceContainerHigh) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val transition = rememberInfiniteTransition(label = "typing")
                for (i in 0..2) {
                    val alpha by transition.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 480, delayMillis = i * 150),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "dot$i",
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.5.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.onSurfaceVariant.copy(alpha = alpha)),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "печатает…",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
