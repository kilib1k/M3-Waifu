package com.m3waifu.app.ui.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    val attributes: List<RobotAttribute> = listOf(RobotAttribute()),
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
)

fun RobotEditSource.toForm(): RobotForm = RobotForm(
    name = name,
    avatar = avatar,
    gender = if (gender in 1..3) gender else 3,
    greeting = greeting,
    scene = scene,
    description = description,
    conversations = conversations,
    attributes = if (attributes.isEmpty()) listOf(RobotAttribute()) else attributes,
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

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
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
                    snackbar.showSnackbar("Не удалось прочитать изображение")
                } else {
                    vm.uploadMoment(data.first, data.second) { url ->
                        form = form.copy(moments = form.moments + MomentDraft(imageUrl = url))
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

    val title = when {
        isEdit -> "Редактирование персонажа"
        cloneFromDetail -> "Клонирование персонажа"
        else -> "Новый персонаж"
    }

    val addTag: () -> Unit = {
        val t = tagInput.trim().trimStart('#').trim()
        if (t.isNotEmpty()) {
            when {
                form.tags.size >= 5 -> scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("Можно добавить не больше 5 хэштегов")
                }
                form.tags.none { it.equals(t, ignoreCase = true) } -> {
                    form = form.copy(tags = form.tags + t)
                    tagInput = ""
                }
                else -> tagInput = ""
            }
        }
    }

    val saveForm: () -> Unit = {
        val name = form.name.trim()
        val avatar = form.avatar.trim()
        when {
            state.saving -> Unit
            name.isEmpty() -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("Введите имя персонажа")
            }
            name.length > 48 -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("Имя не должно превышать 48 символов")
            }
            avatar.isEmpty() -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("Добавьте аватар персонажа")
            }
            state.uploadingAvatar || state.uploadingMoment -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("Дождитесь окончания загрузки изображения")
            }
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
                    backgroundImage = null,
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
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Button(
                        onClick = { saveForm() },
                        enabled = !state.saving && !state.uploadingAvatar && !state.uploadingMoment,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        if (state.saving) {
                            LoadingIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(10.dp))
                            Text("Сохраняю…", style = MaterialTheme.typography.titleMedium)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isEdit) "Сохранить изменения" else "Создать персонажа",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        val loadingInitial = needSource && form.name.isBlank() && form.avatar.isBlank() &&
            (state.loadingSource || state.loadError != null)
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
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!isEdit && !loadingInitial) {
                        item(key = "clone_id") {
                            FormSection(
                                title = "Клонировать по ID",
                                subtitle = "Загрузите существующего персонажа по ID — поля заполнятся автоматически. Промпт переносится только если автор открыл к нему доступ.",
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = cloneIdInput,
                                        onValueChange = { v -> cloneIdInput = v.filter { it.isDigit() }.take(12) },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("ID персонажа") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            val id = cloneIdInput.toLongOrNull()
                                            if (id != null && id > 0L) vm.loadSource(id, forEdit = false)
                                            else scope.launch {
                                                snackbar.currentSnackbarData?.dismiss()
                                                snackbar.showSnackbar("Введите числовой ID персонажа")
                                            }
                                        },
                                        enabled = !state.loadingSource,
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

                    item(key = "main") {
                        FormSection(title = "Основное") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(
                                    url = form.avatar.takeIf { it.isNotBlank() },
                                    size = 84.dp,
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
                                        text = "Рекомендуется вертикальное изображение",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = form.avatar,
                                onValueChange = { form = form.copy(avatar = it.trim()) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Ссылка на аватар") },
                                placeholder = { Text("https://…") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = form.name,
                                onValueChange = { v -> if (v.length <= 48) form = form.copy(name = v) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Имя персонажа") },
                                placeholder = { Text("Например: Элиза") },
                                singleLine = true,
                                supportingText = { Text("${form.name.length}/48") },
                                shape = RoundedCornerShape(16.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Пол",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            val genders = listOf(1 to "Мужской", 2 to "Женский", 3 to "Другое")
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                genders.forEachIndexed { index, (value, label) ->
                                    SegmentedButton(
                                        selected = form.gender == value,
                                        onClick = { form = form.copy(gender = value) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = genders.size),
                                        icon = {},
                                        label = { Text(label, maxLines = 1) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = form.scene,
                                onValueChange = { form = form.copy(scene = it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Краткое описание (сцена)") },
                                placeholder = { Text("Пара слов о персонаже для карточки и шапки профиля") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = form.description,
                                onValueChange = { form = form.copy(description = it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Описание персонажа") },
                                placeholder = { Text("Подробное описание для других пользователей") },
                                minLines = 3,
                                maxLines = 8,
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    }

                    item(key = "greeting") {
                        FormSection(
                            title = "Приветствие",
                            subtitle = "Первое сообщение, которое персонаж отправит в новом чате.",
                        ) {
                            OutlinedTextField(
                                value = form.greeting,
                                onValueChange = { form = form.copy(greeting = it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Например: *улыбается* Привет! Меня зовут Элиза. Что тебя беспокоит?") },
                                minLines = 4,
                                maxLines = 10,
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    }

                    item(key = "prompt") {
                        FormSection(
                            title = "Промпт и примеры диалогов",
                            subtitle = "Характер, правила поведения и примеры реплик. Используйте {{char}} и {{user}}.",
                        ) {
                            OutlinedTextField(
                                value = form.conversations,
                                onValueChange = { form = form.copy(conversations = it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("{{char}}: *улыбается* Привет!\n{{user}}: Привет!\n{{char}}: Как твои дела?") },
                                minLines = 6,
                                maxLines = 16,
                                shape = RoundedCornerShape(16.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Промпт виден другим пользователям только если включён показ промпта в настройках видимости ниже.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    item(key = "memory") {
                        FormSection(
                            title = "Карточки памяти",
                            subtitle = "Ключ — значение: личность, внешность, привычки и другие факты о персонаже.",
                        ) {
                            form.attributes.forEachIndexed { index, attr ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = attr.key,
                                        onValueChange = { v ->
                                            val list = form.attributes.toMutableList()
                                            list[index] = attr.copy(key = v)
                                            form = form.copy(attributes = list)
                                        },
                                        modifier = Modifier.weight(0.42f),
                                        label = { Text("Ключ") },
                                        placeholder = { Text("Личность") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = attr.value,
                                        onValueChange = { v ->
                                            val list = form.attributes.toMutableList()
                                            list[index] = attr.copy(value = v)
                                            form = form.copy(attributes = list)
                                        },
                                        modifier = Modifier.weight(0.58f),
                                        label = { Text("Значение") },
                                        placeholder = { Text("Добрая, но с характером") },
                                        minLines = 1,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    IconButton(
                                        onClick = {
                                            val list = form.attributes.toMutableList()
                                            list.removeAt(index)
                                            form = form.copy(
                                                attributes = if (list.isEmpty()) listOf(RobotAttribute()) else list,
                                            )
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить карточку", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            TextButton(
                                onClick = {
                                    if (form.attributes.size < 30) {
                                        form = form.copy(attributes = form.attributes + RobotAttribute())
                                    }
                                },
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Добавить карточку")
                            }
                        }
                    }

                    item(key = "tags") {
                        FormSection(
                            title = "Хэштеги",
                            subtitle = "До 5 тегов личности — помогают другим быстрее понять персонажа.",
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = tagInput,
                                    onValueChange = { if (it.length <= 30) tagInput = it.replace("\n", " ") },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("Новый хэштег") },
                                    placeholder = { Text("например: заботливый") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(onClick = { addTag() }, enabled = tagInput.isNotBlank() && form.tags.size < 5) {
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
                        FormSection(
                            title = "Категории",
                            subtitle = "Выберите до 3 подходящих категорий (необязательно).",
                        ) {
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
                        FormSection(
                            title = "Голос и фоновая музыка",
                            subtitle = "Необязательные настройки персонализации.",
                        ) {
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
                        FormSection(
                            title = "Lorebook",
                            subtitle = "Мировая библия: факты о мире, которые персонаж вспоминает при упоминании ключевых слов.",
                        ) {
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
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Создать новый lorebook")
                            }
                        }
                    }

                    item(key = "moments") {
                        FormSection(
                            title = "Моменты (сцены)",
                            subtitle = "Изображения, которые персонаж показывает в чате, когда срабатывает условие. Загрузите картинку и опишите, когда её показывать.",
                        ) {
                            form.moments.forEachIndexed { index, moment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = moment.imageUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedTextField(
                                        value = moment.triggerDesc,
                                        onValueChange = { v ->
                                            val list = form.moments.toMutableList()
                                            list[index] = moment.copy(triggerDesc = v)
                                            form = form.copy(moments = list)
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Когда показывать") },
                                        placeholder = { Text("Когда пользователь радуется") },
                                        maxLines = 3,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    IconButton(
                                        onClick = {
                                            form = form.copy(moments = form.moments.filterIndexed { i, _ -> i != index })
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
                                shape = RoundedCornerShape(16.dp),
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
                        FormSection(
                            title = "Руководство по использованию",
                            subtitle = "Необязательно. Публичная подсказка для тех, кто будет общаться с персонажем.",
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Добавить руководство", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Показывается в профиле персонажа",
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
                                OutlinedTextField(
                                    value = form.guide,
                                    onValueChange = { form = form.copy(guide = it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Как общаться с персонажем, какие темы ему нравятся…") },
                                    minLines = 3,
                                    maxLines = 8,
                                    shape = RoundedCornerShape(16.dp),
                                )
                            }
                        }
                    }

                    item(key = "visibility") {
                        FormSection(
                            title = "Настройки видимости",
                            subtitle = "Кто сможет видеть персонажа и его промпт.",
                        ) {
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
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        snackbar.showSnackbar("Lorebook сохранён")
                    }
                }
            },
        )
    }
}

// ---------------------------------------------------------------- building blocks

@Composable
private fun FormSection(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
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
    var title by remember(request) { mutableStateOf(request.title) }
    var description by remember(request) { mutableStateOf(request.description) }
    var entries by remember(request) { mutableStateOf(request.entries) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (request.id > 0) "Редактирование lorebook" else "Новый lorebook") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Описание (необязательно)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))
                entries.forEachIndexed { index, entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(Modifier.padding(10.dp)) {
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
                            OutlinedTextField(
                                value = entry.title,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(title = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Заголовок") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = entry.keywords,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(keywords = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Ключевые слова (через запятую)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = entry.content,
                                onValueChange = { v ->
                                    val list = entries.toMutableList()
                                    list[index] = entry.copy(content = v)
                                    entries = list
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Содержимое") },
                                minLines = 2,
                                maxLines = 6,
                                shape = RoundedCornerShape(12.dp),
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
            }
        },
        confirmButton = {
            TextButton(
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
}
