package com.m3waifu.app.ui.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.m3waifu.app.data.CategoryOption
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.LorebookDetail
import com.m3waifu.app.data.LorebookEntry
import com.m3waifu.app.data.LorebookItem
import com.m3waifu.app.data.MusicTrack
import com.m3waifu.app.data.RobotAttribute
import com.m3waifu.app.data.RobotEditSource
import com.m3waifu.app.data.RobotPayload
import com.m3waifu.app.data.SceneImage
import com.m3waifu.app.data.VoiceItem
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.readImageBytes
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- form model

data class MomentDraft(val imageUrl: String, val triggerDesc: String = "")

data class RobotForm(
    val name: String = "",
    val avatar: String = "",
    val gender: Int = 3,
    val greeting: String = "",
    val scene: String = "",
    val description: String = "",
    val conversations: String = "",
    val attributes: List<RobotAttribute> = emptyList(),
    val categoryIds: Set<Int> = emptySet(),
    val tags: List<String> = emptyList(),
    val visibility: Int = 1,
    val definitionVisibility: Int = 1,
    val guide: String = "",
    val guideEnabled: Boolean = false,
    val voiceId: Int = 0,
    val musicId: Int? = null,
    val lorebookIds: Set<Long> = emptySet(),
    val moments: List<MomentDraft> = emptyList(),
    val backgroundImage: String? = null,
)

fun RobotEditSource.toForm(): RobotForm = RobotForm(
    name = name,
    avatar = avatar,
    gender = if (gender in 1..3) gender else 3,
    greeting = greeting,
    scene = scene,
    description = description,
    conversations = conversations,
    attributes = attributes.filter { it.key.isNotBlank() || it.value.isNotBlank() },
    categoryIds = categoryIds.toSet(),
    tags = tags.take(5),
    visibility = if (visibility == 1) 1 else 0,
    definitionVisibility = if (definitionVisibility == 1) 1 else 0,
    guide = guideForUse,
    guideEnabled = guideUseState == 1 || guideForUse.isNotBlank(),
    voiceId = voiceId,
    musicId = backgroundMusicId,
    lorebookIds = lorebookIds.toSet(),
    moments = sceneImages.map {
        MomentDraft(
            imageUrl = it.image_url,
            triggerDesc = it.trigger_desc.ifBlank { it.trigger }.ifBlank { it.emotion },
        )
    },
    backgroundImage = backgroundImage,
)

// ---------------------------------------------------------------- view model

data class CreateRobotUiState(
    val loadingSource: Boolean = false,
    val loadError: String? = null,
    val categories: List<CategoryOption> = emptyList(),
    val voices: List<VoiceItem> = emptyList(),
    val music: List<MusicTrack> = emptyList(),
    val lorebooks: List<LorebookItem> = emptyList(),
    val uploadingAvatar: Boolean = false,
    val uploadingMoment: Boolean = false,
    val uploadingBackground: Boolean = false,
    val saving: Boolean = false,
    val savingLorebook: Boolean = false,
    val loadingLorebook: Boolean = false,
    val message: String? = null,
    val savedRobotId: Long? = null,
)

class CreateRobotViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(CreateRobotUiState())
    val state: StateFlow<CreateRobotUiState> = _state

    /** Emits a freshly loaded robot source (replayed so the form never misses it). */
    private val _source = MutableSharedFlow<RobotForm>(replay = 1, extraBufferCapacity = 2)
    val source: SharedFlow<RobotForm> = _source

    init {
        loadCatalogs()
    }

    private fun loadCatalogs() {
        viewModelScope.launch {
            val result = coroutineScope {
                val cats = async { runCatching { repo.categoryOptions() }.getOrDefault(emptyList()) }
                val voices = async { runCatching { repo.systemVoices() }.getOrDefault(emptyList()) }
                val music = async { runCatching { repo.musicTracks() }.getOrDefault(emptyList()) }
                val lorebooks = async { runCatching { repo.myLorebooks(page = 1, pageSize = 100).items }.getOrDefault(emptyList()) }
                Quad(cats.await(), voices.await(), music.await(), lorebooks.await())
            }
            _state.update {
                it.copy(
                    categories = result.a,
                    voices = result.b,
                    music = result.c,
                    lorebooks = result.d,
                )
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun reloadLorebooks() {
        viewModelScope.launch {
            runCatching { repo.myLorebooks(page = 1, pageSize = 100).items }
                .onSuccess { list -> _state.update { it.copy(lorebooks = list) } }
        }
    }

    fun loadSource(robotId: Long, forEdit: Boolean) {
        if (_state.value.loadingSource) return
        _state.update { it.copy(loadingSource = true, loadError = null) }
        viewModelScope.launch {
            runCatching { repo.robotEditSource(robotId, forEdit) }
                .onSuccess { src ->
                    _state.update { it.copy(loadingSource = false, loadError = null) }
                    _source.emit(src.toForm())
                    if (src.lorebookIds.isNotEmpty()) reloadLorebooks()
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(loadingSource = false, loadError = e.message ?: "Не удалось загрузить персонажа")
                    }
                }
        }
    }

    fun uploadAvatar(bytes: ByteArray, mime: String, onDone: (String) -> Unit) {
        if (_state.value.uploadingAvatar) return
        _state.update { it.copy(uploadingAvatar = true) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "robot_avatar") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingAvatar = false) }
                    onDone(url)
                }
                .onFailure { e ->
                    _state.update { it.copy(uploadingAvatar = false, message = e.message ?: "Не удалось загрузить аватар") }
                }
        }
    }

    fun uploadMoment(bytes: ByteArray, mime: String, onDone: (String) -> Unit) {
        if (_state.value.uploadingMoment) return
        _state.update { it.copy(uploadingMoment = true) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "scene_image") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingMoment = false) }
                    onDone(url)
                }
                .onFailure { e ->
                    _state.update { it.copy(uploadingMoment = false, message = e.message ?: "Не удалось загрузить изображение") }
                }
        }
    }

    fun uploadBackground(bytes: ByteArray, mime: String, onDone: (String) -> Unit) {
        if (_state.value.uploadingBackground) return
        _state.update { it.copy(uploadingBackground = true) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "robot_background") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingBackground = false) }
                    onDone(url)
                }
                .onFailure { e ->
                    _state.update { it.copy(uploadingBackground = false, message = e.message ?: "Не удалось загрузить фон") }
                }
        }
    }

    fun save(payload: RobotPayload, editId: Long?) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching {
                if (editId != null && editId > 0) repo.updateRobot(payload.copy(robotsId = editId))
                else repo.createRobot(payload)
            }
                .onSuccess { id ->
                    _state.update { it.copy(saving = false, savedRobotId = id) }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            saving = false,
                            message = e.message ?: "Не удалось сохранить персонажа",
                        )
                    }
                }
        }
    }

    fun loadLorebook(id: Long, onLoaded: (LorebookDetail) -> Unit) {
        if (_state.value.loadingLorebook) return
        _state.update { it.copy(loadingLorebook = true) }
        viewModelScope.launch {
            runCatching { repo.lorebookDetail(id) }
                .onSuccess { d ->
                    _state.update { it.copy(loadingLorebook = false) }
                    onLoaded(d)
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingLorebook = false, message = e.message ?: "Не удалось загрузить lorebook") }
                }
        }
    }

    fun saveLorebook(
        id: Long?,
        title: String,
        description: String,
        entries: List<LorebookEntry>,
        onSaved: (LorebookItem?) -> Unit,
    ) {
        if (_state.value.savingLorebook) return
        _state.update { it.copy(savingLorebook = true) }
        viewModelScope.launch {
            runCatching { repo.saveLorebook(id, title, description, entries) }
                .onSuccess { item ->
                    _state.update { it.copy(savingLorebook = false) }
                    onSaved(item)
                    reloadLorebooks()
                }
                .onFailure { e ->
                    _state.update { it.copy(savingLorebook = false, message = e.message ?: "Не удалось сохранить lorebook") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun consumeSaved() {
        _state.update { it.copy(savedRobotId = null) }
    }
}

// ---------------------------------------------------------------- screen

private data class MemoryCardEditorRequest(
    val index: Int?,
    val key: String,
    val value: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRobotScreen(
    robotId: Long,
    clone: Boolean,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val vm: CreateRobotViewModel = rememberContainerVm { CreateRobotViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val isEdit = robotId > 0L && !clone
    val cloneFromDetail = robotId > 0L && clone
    val needSource = isEdit || cloneFromDetail

    var form by remember { mutableStateOf(RobotForm()) }
    var cloneIdInput by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(false) }
    var lorebookEditor by remember { mutableStateOf<LorebookEditorRequest?>(null) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showImagePreview by remember { mutableStateOf(false) }
    var memoryEditor by remember { mutableStateOf<MemoryCardEditorRequest?>(null) }
    var showSortMemory by remember { mutableStateOf(false) }
    var promptEditor by remember { mutableStateOf(false) }
    var guideEditor by remember { mutableStateOf(false) }
    var momentTriggerEditor by remember { mutableStateOf<Int?>(null) }

    fun showMessage(text: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text)
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Не удалось прочитать изображение")
                } else {
                    vm.uploadAvatar(data.first, data.second) { url -> form = form.copy(avatar = url) }
                }
            }
        }
    }
    val momentPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Не удалось прочитать изображение")
                } else {
                    vm.uploadMoment(data.first, data.second) { url ->
                        form = form.copy(moments = form.moments + MomentDraft(imageUrl = url))
                    }
                }
            }
        }
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Не удалось прочитать изображение")
                } else {
                    vm.uploadBackground(data.first, data.second) { url ->
                        form = form.copy(backgroundImage = url)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.source.collect { loaded -> form = loaded }
    }
    LaunchedEffect(robotId, clone) {
        if (needSource) vm.loadSource(robotId, isEdit)
    }
    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }
    LaunchedEffect(state.savedRobotId) {
        val id = state.savedRobotId
        if (id != null && id > 0L) {
            vm.consumeSaved()
            onSaved(id)
        }
    }

    val addTag: () -> Unit = {
        val t = tagInput.trim().trimStart('#').trim()
        if (t.isNotEmpty()) {
            when {
                form.tags.size >= 5 -> showMessage("Можно добавить не больше 5 хэштегов")
                form.tags.none { it.equals(t, ignoreCase = true) } -> {
                    form = form.copy(tags = form.tags + t)
                    tagInput = ""
                }
                else -> tagInput = ""
            }
        }
    }

    val addMemoryCard: () -> Unit = {
        if (form.attributes.size >= 100) {
            showMessage("Можно добавить не больше 100 карточек памяти")
        } else {
            memoryEditor = MemoryCardEditorRequest(index = null, key = "", value = "")
        }
    }

    val saveForm: () -> Unit = {
        val name = form.name.trim()
        val avatar = form.avatar.trim()
        when {
            state.saving -> Unit
            name.isEmpty() -> showMessage("Введите имя персонажа")
            name.length > 48 -> showMessage("Имя не должно превышать 48 символов")
            avatar.isEmpty() -> showMessage("Добавьте аватар персонажа")
            state.uploadingAvatar || state.uploadingMoment || state.uploadingBackground ->
                showMessage("Дождитесь окончания загрузки изображения")
            else -> {
                val payload = RobotPayload(
                    robotsId = if (isEdit) robotId else null,
                    robotName = name,
                    avatar = avatar,
                    gender = form.gender,
                    greeting = form.greeting.trim(),
                    scene = form.scene.trim(),
                    robotDescription = form.description.trim(),
                    conversations = form.conversations.trim(),
                    attributes = form.attributes
                        .map { RobotAttribute(it.key.trim(), it.value.trim()) }
                        .filter { it.key.isNotEmpty() || it.value.isNotEmpty() },
                    categories = form.categoryIds.toList(),
                    tags = form.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5),
                    visibility = form.visibility,
                    definitionVisibility = form.definitionVisibility,
                    guideForUse = if (form.guideEnabled) form.guide.trim() else "",
                    guideUseState = if (form.guideEnabled && form.guide.isNotBlank()) 1 else 0,
                    voiceId = form.voiceId,
                    backgroundMusicId = form.musicId,
                    lorebookIds = form.lorebookIds.toList(),
                    sceneImages = form.moments.map {
                        SceneImage(image_url = it.imageUrl, trigger_desc = it.triggerDesc.trim())
                    },
                    backgroundImage = form.backgroundImage?.trim()?.takeIf { it.isNotEmpty() },
                )
                vm.save(payload, if (isEdit) robotId else null)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            isEdit -> "Редактирование"
                            cloneFromDetail -> "Клонирование"
                            else -> "Новый персонаж"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = { showBackgroundSheet = true }) {
                        Text(
                            text = "Изменить фон",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    GradientActionButton(
                        text = when {
                            state.saving -> "Сохраняю…"
                            isEdit -> "Сохранить изменения"
                            else -> "Создать персонажа"
                        },
                        onClick = { saveForm() },
                        enabled = !state.saving && !state.uploadingAvatar &&
                            !state.uploadingMoment && !state.uploadingBackground,
                        loading = state.saving,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            when {
                needSource && form.name.isBlank() && form.avatar.isBlank() && state.loadingSource -> {
                    LoadingBox(Modifier.fillMaxSize())
                }
                needSource && form.name.isBlank() && form.avatar.isBlank() && state.loadError != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        MessageState(
                            icon = Icons.Rounded.CloudOff,
                            title = "Не удалось загрузить персонажа",
                            subtitle = state.loadError,
                            actionText = "Повторить",
                            onAction = { vm.loadSource(robotId, isEdit) },
                            primaryAction = true,
                        )
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!isEdit) {
                        item(key = "clone_id") {
                            Column(Modifier.fillMaxWidth()) {
                                SectionHeader(
                                    title = "Клонировать по ID",
                                    subtitle = "Загрузите существующего персонажа — поля заполнятся автоматически. Промпт переносится только если автор открыл к нему доступ.",
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressiveField(
                                        value = cloneIdInput,
                                        onValueChange = { v -> cloneIdInput = v.filter { it.isDigit() }.take(12) },
                                        modifier = Modifier.weight(1f),
                                        placeholder = "ID персонажа",
                                        singleLine = true,
                                        maxLength = 12,
                                        showCounter = false,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            val id = cloneIdInput.toLongOrNull()
                                            if (id != null && id > 0L) vm.loadSource(id, forEdit = false)
                                            else showMessage("Введите числовой ID персонажа")
                                        },
                                        enabled = !state.loadingSource,
                                        shape = RoundedCornerShape(18.dp),
                                    ) { Text("Загрузить") }
                                }
                                if (state.loadingSource) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        LoadingIndicator(modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Загружаю персонажа…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                state.loadError?.let { err ->
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "cover_avatar") {
                        Column(Modifier.fillMaxWidth()) {
                            val background = form.backgroundImage?.takeIf { it.isNotBlank() }
                            val hasPreview = background != null || form.avatar.isNotBlank()
                            Surface(
                                onClick = {
                                    if (hasPreview) showImagePreview = true else showBackgroundSheet = true
                                },
                                modifier = Modifier.fillMaxWidth().height(152.dp),
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    if (background != null) {
                                        AsyncImage(
                                            model = background,
                                            contentDescription = "Фон персонажа",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            Modifier.matchParentSize().background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0x22000000), Color(0xAA0B0816)),
                                                ),
                                            ),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                                            contentDescription = null,
                                            tint = if (background != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Нажмите, чтобы просмотреть",
                                            color = if (background != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(
                                    url = form.avatar.takeIf { it.isNotBlank() },
                                    size = 82.dp,
                                    fallbackIcon = Icons.Rounded.Person,
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            avatarPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        enabled = !state.uploadingAvatar,
                                        shape = RoundedCornerShape(16.dp),
                                    ) {
                                        if (state.uploadingAvatar) {
                                            LoadingIndicator(modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Загрузка…")
                                        } else {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Загрузить фото")
                                        }
                                    }
                                    Text(
                                        text = "Аватар · рекомендуется вертикальное изображение",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            ExpressiveField(
                                value = form.avatar,
                                onValueChange = { form = form.copy(avatar = it.trim()) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Ссылка на аватар https://…",
                                singleLine = true,
                                maxLength = 1000,
                                showCounter = false,
                            )
                        }
                    }

                    item(key = "name_gender") {
                        Column(Modifier.fillMaxWidth()) {
                            ExpressiveField(
                                value = form.name,
                                onValueChange = { v -> if (v.length <= 48) form = form.copy(name = v) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Имя персонажа",
                                singleLine = true,
                                maxLength = 48,
                                showCounter = true,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Пол",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            val genders = listOf(1 to "Мужской", 2 to "Женский", 3 to "Небинарный")
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                genders.forEachIndexed { index, (value, label) ->
                                    SegmentedButton(
                                        selected = form.gender == value,
                                        onClick = { form = form.copy(gender = value) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = genders.size),
                                        icon = {},
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }
                    }

                    item(key = "scene") {
                        ExpressiveField(
                            value = form.scene,
                            onValueChange = { form = form.copy(scene = it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "Краткое описание (сцена) — пара слов о персонаже для карточки",
                            minLines = 2,
                            maxLines = 4,
                            maxLength = 200,
                            showCounter = true,
                            showTokens = true,
                        )
                    }

                    item(key = "description") {
                        ExpressiveField(
                            value = form.description,
                            onValueChange = { form = form.copy(description = it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "Описание персонажа — расскажите о нём другим пользователям",
                            minLines = 4,
                            maxLines = 9,
                            maxLength = 1000,
                            showCounter = true,
                            showTokens = true,
                        )
                    }

                    item(key = "memory") {
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Карточка памяти (${form.attributes.size}/100)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                IconButton(onClick = addMemoryCard, modifier = Modifier.size(38.dp)) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Добавить карточку памяти",
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showMessage(
                                            "Карточка памяти — это факт о персонаже: личность, внешность, привычки, отношения. " +
                                                "Кнопки внизу карточки вставляют {{user}} и {{char}}.",
                                        )
                                    },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Info,
                                        contentDescription = "Подсказка",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (form.attributes.size > 1) {
                                    TextButton(onClick = { showSortMemory = true }) {
                                        Text("Сортировать", style = MaterialTheme.typography.labelLarge)
                                        Icon(
                                            Icons.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Советы: Напишите уникальные черты вашего персонажа.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 0.dp, bottom = 10.dp),
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                item(key = "add_memory_tile") {
                                    Surface(
                                        onClick = addMemoryCard,
                                        modifier = Modifier.size(width = 96.dp, height = 100.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Добавить карточку памяти",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                    }
                                }
                                itemsIndexed(
                                    items = form.attributes,
                                    key = { index, _ -> "memory_card_$index" },
                                ) { index, attr ->
                                    Surface(
                                        onClick = { memoryEditor = MemoryCardEditorRequest(index, attr.key, attr.value) },
                                        modifier = Modifier.width(152.dp).height(100.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Column(Modifier.fillMaxSize().padding(12.dp)) {
                                            Text(
                                                text = attr.key.ifBlank { "Без названия" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = attr.value.ifBlank { "Нажмите, чтобы заполнить" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (attr.value.isBlank()) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "greeting") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Приветствие",
                                subtitle = "Что персонаж скажет, чтобы начать разговор?",
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpressiveField(
                                value = form.greeting,
                                onValueChange = { form = form.copy(greeting = it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Например: *улыбается* Привет! Меня зовут Элиза. Что тебя беспокоит?",
                                minLines = 4,
                                maxLines = 10,
                                maxLength = 1000,
                                showCounter = true,
                                showTokens = true,
                            )
                        }
                    }

                    item(key = "prompt") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Промпт и примеры диалогов",
                                subtitle = "Характер, правила поведения и примеры реплик.",
                            )
                            Spacer(Modifier.height(8.dp))
                            EditorPreviewCard(
                                text = form.conversations,
                                placeholder = "Нажмите, чтобы заполнить промпт и примеры диалогов…",
                                onClick = { promptEditor = true },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Промпт виден другим пользователям только если включён показ промпта в настройках видимости ниже.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }

                    item(key = "tags") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Хэштеги",
                                subtitle = "До 5 тегов личности — помогают другим быстрее понять персонажа.",
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExpressiveField(
                                    value = tagInput,
                                    onValueChange = { if (it.length <= 30) tagInput = it.replace("\n", " ") },
                                    modifier = Modifier.weight(1f),
                                    placeholder = "Новый хэштег, например: заботливый",
                                    singleLine = true,
                                    maxLength = 30,
                                    showCounter = false,
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = { addTag() },
                                    enabled = tagInput.isNotBlank() && form.tags.size < 5,
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Добавить хэштег")
                                }
                            }
                            if (form.tags.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    form.tags.forEach { tag ->
                                        RemovableChip(text = "#$tag", onRemove = {
                                            form = form.copy(tags = form.tags - tag)
                                        })
                                    }
                                }
                            }
                        }
                    }

                    item(key = "categories") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Категории",
                                subtitle = "Выберите до 3 подходящих категорий (необязательно).",
                            )
                            Spacer(Modifier.height(8.dp))
                            if (state.categories.isEmpty()) {
                                Text(
                                    text = "Категории не загрузились — их можно выбрать позже в редакторе.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(0.dp),
                                ) {
                                    state.categories.forEach { option ->
                                        val selected = option.id in form.categoryIds
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                form = if (selected) {
                                                    form.copy(categoryIds = form.categoryIds - option.id)
                                                } else if (form.categoryIds.size < 3) {
                                                    form.copy(categoryIds = form.categoryIds + option.id)
                                                } else form
                                            },
                                            label = { Text(option.name, maxLines = 1) },
                                            leadingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            } else null,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "voice_music") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Голос и фоновая музыка",
                                subtitle = "Необязательные настройки персонализации.",
                            )
                            Spacer(Modifier.height(8.dp))
                            val voiceTitle = state.voices.firstOrNull { it.vo_id.toInt() == form.voiceId }?.vo_name
                                ?.takeIf { it.isNotBlank() } ?: "Без голоса"
                            val music = state.music.firstOrNull { it.id == form.musicId }
                            val musicTitle = if (music == null) "Без музыки" else {
                                music.song_name + (music.group?.name?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                            }
                            PickerFieldRow(
                                label = "Голос",
                                value = voiceTitle,
                                onClick = { showVoicePicker = true },
                            )
                            Spacer(Modifier.height(10.dp))
                            PickerFieldRow(
                                label = "Фоновая музыка",
                                value = musicTitle,
                                onClick = { showMusicPicker = true },
                            )
                        }
                    }

                    item(key = "lorebook") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Lorebook",
                                subtitle = "Мировая библия: факты о мире, которые персонаж вспоминает при упоминании ключевых слов.",
                            )
                            Spacer(Modifier.height(8.dp))
                            if (state.lorebooks.isEmpty()) {
                                Text(
                                    text = "У вас пока нет lorebook-записей.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                state.lorebooks.forEach { lb ->
                                    val checked = lb.id in form.lorebookIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                form = form.copy(
                                                    lorebookIds = if (checked) form.lorebookIds - lb.id
                                                    else form.lorebookIds + lb.id,
                                                )
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { on ->
                                                form = form.copy(
                                                    lorebookIds = if (on) form.lorebookIds + lb.id
                                                    else form.lorebookIds - lb.id,
                                                )
                                            },
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = lb.title.ifBlank { "Без названия" },
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (lb.description.isNotBlank()) {
                                                Text(
                                                    text = lb.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${lb.entry_count} зап.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        IconButton(
                                            onClick = {
                                                vm.loadLorebook(lb.id) { d ->
                                                    lorebookEditor = LorebookEditorRequest(
                                                        id = d.id,
                                                        title = d.title,
                                                        description = d.description,
                                                        entries = d.entries.map {
                                                            LoreEntryDraft(
                                                                id = it.id,
                                                                title = it.title,
                                                                keywords = it.keywords.joinToString(", "),
                                                                content = it.content,
                                                            )
                                                        },
                                                    )
                                                }
                                            },
                                            enabled = !state.loadingLorebook,
                                        ) {
                                            if (state.loadingLorebook) {
                                                LoadingIndicator(modifier = Modifier.size(18.dp))
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = "Редактировать lorebook",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    lorebookEditor = LorebookEditorRequest(id = 0, title = "", description = "", entries = emptyList())
                                },
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Создать новый lorebook")
                            }
                        }
                    }

                    item(key = "moments") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Моменты (сцены)",
                                subtitle = "Изображения, которые персонаж показывает в чате, когда срабатывает условие.",
                            )
                            Spacer(Modifier.height(10.dp))
                            form.moments.forEachIndexed { index, moment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = moment.imageUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Surface(
                                        onClick = { momentTriggerEditor = index },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            Text(
                                                text = "Когда показывать",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = moment.triggerDesc.ifBlank { "Нажмите, чтобы описать условие" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (moment.triggerDesc.isBlank()) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            form = form.copy(moments = form.moments.filterIndexed { i, _ -> i != index })
                                            if (momentTriggerEditor == index) momentTriggerEditor = null
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить момент", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    momentPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = !state.uploadingMoment && form.moments.size < 10,
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                if (state.uploadingMoment) {
                                    LoadingIndicator(modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Загрузка…")
                                } else {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Добавить момент")
                                }
                            }
                        }
                    }

                    item(key = "guide") {
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Руководство по использованию",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Публичная подсказка для тех, кто будет общаться с персонажем",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = form.guideEnabled,
                                    onCheckedChange = { form = form.copy(guideEnabled = it) },
                                )
                            }
                            if (form.guideEnabled) {
                                Spacer(Modifier.height(8.dp))
                                EditorPreviewCard(
                                    text = form.guide,
                                    placeholder = "Нажмите, чтобы написать руководство…",
                                    onClick = { guideEditor = true },
                                )
                            }
                        }
                    }

                    item(key = "visibility") {
                        Column(Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "Настройки видимости",
                                subtitle = "Кто сможет видеть персонажа и его промпт.",
                            )
                            Spacer(Modifier.height(8.dp))
                            val options = listOf(1 to "Публичный", 0 to "Приватный")
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                options.forEachIndexed { index, (value, label) ->
                                    SegmentedButton(
                                        selected = form.visibility == value,
                                        onClick = { form = form.copy(visibility = value) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                        icon = {},
                                        label = { Text(label, maxLines = 1) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (form.visibility == 1) "Персонаж будет виден другим пользователям на платформе."
                                else "Персонаж будет виден только вам.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Разрешить смотреть промпт", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Другие пользователи увидят промпт и примеры диалогов в профиле персонажа",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = form.definitionVisibility == 1,
                                    onCheckedChange = {
                                        form = form.copy(definitionVisibility = if (it) 1 else 0)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImagePreview) {
        val previewModel = form.backgroundImage?.takeIf { it.isNotBlank() } ?: form.avatar.takeIf { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { showImagePreview = false },
            confirmButton = { TextButton(onClick = { showImagePreview = false }) { Text("Закрыть") } },
            title = { Text("Предпросмотр") },
            text = {
                if (!previewModel.isNullOrBlank()) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = "Предпросмотр",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                } else {
                    Text("Изображение не выбрано")
                }
            },
        )
    }

    if (showBackgroundSheet) {
        BackgroundSheet(
            value = form.backgroundImage.orEmpty(),
            uploading = state.uploadingBackground,
            onValueChange = { value ->
                form = form.copy(backgroundImage = value.trim().takeIf { it.isNotEmpty() })
            },
            onPick = {
                backgroundPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onDismiss = { showBackgroundSheet = false },
        )
    }

    memoryEditor?.let { request ->
        MemoryCardEditorSheet(
            request = request,
            onDismiss = { memoryEditor = null },
            onSave = { key, value ->
                val list = form.attributes.toMutableList()
                if (request.index != null && request.index in list.indices) {
                    list[request.index] = RobotAttribute(key, value)
                } else {
                    list.add(RobotAttribute(key, value))
                }
                form = form.copy(attributes = list)
                memoryEditor = null
            },
            onDelete = if (request.index != null) {
                {
                    val list = form.attributes.toMutableList()
                    if (request.index in list.indices) list.removeAt(request.index)
                    form = form.copy(attributes = list)
                    memoryEditor = null
                }
            } else null,
        )
    }

    if (showSortMemory) {
        MemorySortDialog(
            items = form.attributes,
            onMove = { from, to ->
                if (from in form.attributes.indices && to in form.attributes.indices) {
                    val list = form.attributes.toMutableList()
                    val item = list.removeAt(from)
                    list.add(to, item)
                    form = form.copy(attributes = list)
                }
            },
            onDismiss = { showSortMemory = false },
        )
    }

    if (promptEditor) {
        TextEditorSheet(
            title = "Промпт",
            helper = "Опишите характер, правила поведения и примеры диалогов. Кнопки внизу вставляют {{user}} и {{char}}.",
            initialValue = form.conversations,
            placeholder = "{{char}}: *улыбается* Привет!\n{{user}}: Привет!\n{{char}}: Как твои дела?",
            maxLength = 4000,
            minLines = 7,
            showTokens = true,
            onDismiss = { promptEditor = false },
            onConfirm = {
                form = form.copy(conversations = it)
                promptEditor = false
            },
        )
    }

    if (guideEditor) {
        TextEditorSheet(
            title = "Руководство по использованию",
            helper = "Эта информация будет публично доступна при любых обстоятельствах.",
            initialValue = form.guide,
            placeholder = "Как общаться с персонажем, какие темы ему нравятся…",
            maxLength = 1000,
            minLines = 4,
            showTokens = true,
            onDismiss = { guideEditor = false },
            onConfirm = {
                form = form.copy(guide = it)
                guideEditor = false
            },
        )
    }

    val momentIndex = momentTriggerEditor
    if (momentIndex != null && momentIndex in form.moments.indices) {
        TextEditorSheet(
            title = "Когда показывать",
            helper = "Опишите ситуацию, в которой персонаж покажет этот момент.",
            initialValue = form.moments[momentIndex].triggerDesc,
            placeholder = "Например: когда пользователь делится хорошей новостью или делает комплимент",
            maxLength = 300,
            minLines = 4,
            showTokens = true,
            onDismiss = { momentTriggerEditor = null },
            onConfirm = { value ->
                val list = form.moments.toMutableList()
                if (momentIndex in list.indices) {
                    list[momentIndex] = list[momentIndex].copy(triggerDesc = value)
                }
                form = form.copy(moments = list)
                momentTriggerEditor = null
            },
        )
    }

    if (showVoicePicker) {
        PickerDialog(
            title = "Голос персонажа",
            options = listOf(PickerOption(0, "Без голоса")) + state.voices.map {
                PickerOption(
                    key = it.vo_id.toInt(),
                    title = it.vo_name.ifBlank { "Голос ${it.vo_id}" },
                    subtitle = it.tags.take(3).joinToString(", "),
                )
            },
            selectedKey = form.voiceId,
            onSelect = { key ->
                form = form.copy(voiceId = key)
                showVoicePicker = false
            },
            onDismiss = { showVoicePicker = false },
        )
    }

    if (showMusicPicker) {
        PickerDialog(
            title = "Фоновая музыка",
            options = listOf(PickerOption(0, "Без музыки")) + state.music.map {
                PickerOption(
                    key = it.id,
                    title = it.song_name,
                    subtitle = it.group?.name.orEmpty(),
                )
            },
            selectedKey = form.musicId ?: 0,
            onSelect = { key ->
                form = form.copy(musicId = if (key == 0) null else key)
                showMusicPicker = false
            },
            onDismiss = { showMusicPicker = false },
        )
    }

    lorebookEditor?.let { request ->
        LorebookEditorDialog(
            request = request,
            saving = state.savingLorebook,
            onDismiss = { lorebookEditor = null },
            onSave = { title, description, entries ->
                vm.saveLorebook(
                    id = if (request.id > 0) request.id else null,
                    title = title,
                    description = description,
                    entries = entries,
                ) { item ->
                    if (item != null && item.id > 0) {
                        form = form.copy(lorebookIds = form.lorebookIds + item.id)
                    }
                    lorebookEditor = null
                    showMessage("Lorebook сохранён")
                }
            },
        )
    }
}

// ---------------------------------------------------------------- building blocks

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExpressiveField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    maxLength: Int = 0,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 12,
    showCounter: Boolean = maxLength > 0,
    showTokens: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val colors = MaterialTheme.colorScheme
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(value, TextRange(value.length)))
    }
    LaunchedEffect(value) {
        if (value != fieldValue.text) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }
    }

    fun insertToken(token: String) {
        val text = fieldValue.text
        val start = fieldValue.selection.start.coerceIn(0, text.length)
        val end = fieldValue.selection.end.coerceIn(0, text.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val updated = text.replaceRange(from, to, token)
        if (maxLength > 0 && updated.length > maxLength) return
        val cursor = from + token.length
        fieldValue = TextFieldValue(updated, TextRange(cursor))
        onValueChange(updated)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { updated ->
                    if (maxLength <= 0 || updated.text.length <= maxLength || updated.text.length < fieldValue.text.length) {
                        fieldValue = updated
                        if (updated.text != value) onValueChange(updated.text)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = textStyle.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                singleLine = singleLine,
                minLines = if (singleLine) 1 else minLines,
                maxLines = if (singleLine) 1 else maxLines,
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxWidth()) {
                        if (fieldValue.text.isEmpty() && placeholder.isNotBlank()) {
                            Text(
                                text = placeholder,
                                style = textStyle,
                                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (showCounter && maxLength > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${value.length}/$maxLength",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End),
                )
            }
            if (showTokens) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    TokenInsertButton(label = "{{пользователь}}") { insertToken("{{user}}") }
                    TokenInsertButton(label = "{{персонаж}}") { insertToken("{{char}}") }
                }
            }
        }
    }
}

@Composable
private fun TokenInsertButton(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.AddCircleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val active = enabled && !loading
    val brush = if (active) {
        Brush.horizontalGradient(listOf(Color(0xFF4C8DFF), Color(0xFF8B5CF6)))
    } else {
        Brush.horizontalGradient(listOf(colors.surfaceContainerHighest, colors.surfaceContainerHigh))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(brush)
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            LoadingIndicator(
                modifier = Modifier.size(22.dp),
                color = if (enabled) Color.White else colors.onSurfaceVariant,
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun EditorPreviewCard(
    text: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text.ifBlank { placeholder },
                style = MaterialTheme.typography.bodyLarge,
                color = if (text.isBlank()) colors.onSurfaceVariant.copy(alpha = 0.72f) else colors.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Редактировать",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- sheets

@Composable
private fun BackgroundSheet(
    value: String,
    uploading: Boolean,
    onValueChange: (String) -> Unit,
    onPick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Фон персонажа",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Вертикальное изображение 9:16. Показывается в профиле персонажа и в чате.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            if (value.isNotBlank()) {
                AsyncImage(
                    model = value,
                    contentDescription = "Фон персонажа",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
                Spacer(Modifier.height(12.dp))
            }
            OutlinedButton(
                onClick = onPick,
                enabled = !uploading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
            ) {
                if (uploading) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Загрузка…")
                } else {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Загрузить изображение")
                }
            }
            Spacer(Modifier.height(10.dp))
            ExpressiveField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Ссылка на изображение https://…",
                singleLine = true,
                maxLength = 1000,
                showCounter = false,
            )
            if (value.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { onValueChange("") }) {
                    Text("Убрать фон", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(14.dp))
            GradientActionButton(
                text = "Готово",
                onClick = onDismiss,
                enabled = !uploading,
            )
        }
    }
}

@Composable
private fun MemoryCardEditorSheet(
    request: MemoryCardEditorRequest,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var key by remember { mutableStateOf(request.key) }
    var value by remember { mutableStateOf(request.value) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Карточка памяти",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Удалить карточку памяти",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            ExpressiveField(
                value = key,
                onValueChange = { key = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Заголовок или метка, например, Личность",
                singleLine = true,
                maxLength = 50,
                showCounter = false,
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Содержание или история\nнапример, Внешний вид: добрый/интроверт,\nсложная психика",
                maxLength = 2000,
                minLines = 6,
                maxLines = 12,
                showCounter = true,
                showTokens = true,
            )
            Spacer(Modifier.height(16.dp))
            GradientActionButton(
                text = "Подтвердить",
                onClick = { onSave(key.trim(), value.trim()) },
                enabled = key.isNotBlank() && value.isNotBlank(),
            )
        }
    }
}

@Composable
private fun MemorySortDialog(
    items: List<RobotAttribute>,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сортировать карточки") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                items.forEachIndexed { index, attr ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = attr.key.ifBlank { "Без названия" },
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (attr.value.isNotBlank()) {
                                Text(
                                    text = attr.value,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onMove(index, index - 1) },
                            enabled = index > 0,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше")
                        }
                        IconButton(
                            onClick = { onMove(index, index + 1) },
                            enabled = index < items.lastIndex,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
    )
}

@Composable
private fun TextEditorSheet(
    title: String,
    initialValue: String,
    placeholder: String,
    maxLength: Int,
    helper: String? = null,
    showTokens: Boolean = true,
    minLines: Int = 5,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initialValue) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }
            if (!helper.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            ExpressiveField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = placeholder,
                maxLength = maxLength,
                minLines = minLines,
                maxLines = 12,
                showCounter = true,
                showTokens = showTokens,
            )
            Spacer(Modifier.height(16.dp))
            GradientActionButton(
                text = "Подтвердить",
                onClick = { onConfirm(value.trim()) },
            )
        }
    }
}

@Composable
private fun RemovableChip(text: String, onRemove: () -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .padding(4.dp),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun PickerFieldRow(label: String, value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class PickerOption(val key: Int, val title: String, val subtitle: String = "")

@Composable
private fun PickerDialog(
    title: String,
    options: List<PickerOption>,
    selectedKey: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    val selected = option.key == selectedKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option.key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (option.subtitle.isNotBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

// ---------------------------------------------------------------- lorebook editor

private data class LoreEntryDraft(
    val id: Long = 0,
    val title: String = "",
    val keywords: String = "",
    val content: String = "",
)

private data class LorebookEditorRequest(
    val id: Long,
    val title: String,
    val description: String,
    val entries: List<LoreEntryDraft>,
)

@Composable
private fun LorebookEditorDialog(
    request: LorebookEditorRequest,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, List<LorebookEntry>) -> Unit,
) {
    var title by remember { mutableStateOf(request.title) }
    var description by remember { mutableStateOf(request.description) }
    var entries by remember { mutableStateOf(request.entries) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (request.id > 0) "Редактирование lorebook" else "Новый lorebook",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss, enabled = !saving) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                ExpressiveField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Название",
                    singleLine = true,
                    maxLength = 80,
                    showCounter = true,
                )
                Spacer(Modifier.height(8.dp))
                ExpressiveField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Описание (необязательно)",
                    maxLength = 500,
                    minLines = 2,
                    maxLines = 4,
                    showCounter = true,
                )
                Spacer(Modifier.height(12.dp))
                entries.forEachIndexed { index, entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Запись ${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        entries = entries.filterIndexed { i, _ -> i != index }
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Удалить запись",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            ExpressiveField(
                                value = entry.title,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(title = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Заголовок",
                                singleLine = true,
                                maxLength = 80,
                                showCounter = false,
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpressiveField(
                                value = entry.keywords,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(keywords = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Ключевые слова (через запятую)",
                                singleLine = true,
                                maxLength = 300,
                                showCounter = false,
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpressiveField(
                                value = entry.content,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(content = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "Содержимое",
                                maxLength = 2000,
                                minLines = 3,
                                maxLines = 8,
                                showCounter = true,
                                showTokens = true,
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { entries = entries + LoreEntryDraft() },
                    enabled = entries.size < 50,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Добавить запись")
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(10.dp))
            GradientActionButton(
                text = if (saving) "Сохраняю…" else "Сохранить",
                onClick = {
                    val cleaned = entries
                        .filter { it.title.isNotBlank() || it.content.isNotBlank() }
                        .mapIndexed { index, e ->
                            LorebookEntry(
                                id = e.id,
                                title = e.title.trim(),
                                content = e.content.trim(),
                                keywords = e.keywords.split(",", "，", ";")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinct(),
                                sort = index,
                            )
                        }
                    onSave(title.trim(), description.trim(), cleaned)
                },
                enabled = title.isNotBlank() && !saving,
                loading = saving,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
