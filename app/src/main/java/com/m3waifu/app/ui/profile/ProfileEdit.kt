package com.m3waifu.app.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.UserProfile
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.readImageBytes
import com.m3waifu.app.ui.create.ExpressiveField
import com.m3waifu.app.ui.create.GradientActionButton
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileEditState(
    val uploadingAvatar: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
)

class ProfileEditViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(ProfileEditState())
    val state: StateFlow<ProfileEditState> = _state

    fun reset() {
        _state.value = ProfileEditState()
    }

    fun setError(message: String?) {
        _state.update { it.copy(error = message) }
    }

    fun uploadAvatar(bytes: ByteArray, mime: String, onDone: (String) -> Unit) {
        if (_state.value.uploadingAvatar || _state.value.saving) return
        _state.update { it.copy(uploadingAvatar = true, error = null) }
        viewModelScope.launch {
            runCatching { repo.uploadImage(bytes, mime, dir = "user_avatar") }
                .onSuccess { url ->
                    _state.update { it.copy(uploadingAvatar = false, error = null) }
                    onDone(url)
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.update {
                        it.copy(
                            uploadingAvatar = false,
                            error = e.message ?: "Не удалось загрузить аватар",
                        )
                    }
                }
        }
    }

    fun save(
        name: String,
        gender: Int,
        avatar: String?,
        authorNote: String,
        onSaved: (UserProfile) -> Unit,
    ) {
        if (_state.value.saving || _state.value.uploadingAvatar) return
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            runCatching {
                repo.updateProfile(
                    name = name,
                    gender = gender,
                    avatar = avatar,
                    authorNote = authorNote,
                )
            }
                .onSuccess { profile ->
                    _state.update { it.copy(saving = false, error = null) }
                    onSaved(profile)
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.update {
                        it.copy(
                            saving = false,
                            error = e.message ?: "Не удалось сохранить профиль",
                        )
                    }
                }
        }
    }
}

@Composable
fun ProfileEditSheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSaved: (UserProfile) -> Unit,
) {
    val vm: ProfileEditViewModel = rememberContainerVm(key = "profile_edit") { ProfileEditViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { vm.reset() }

    val initialGender = remember { profile.gender.takeIf { it in 1..3 } ?: 1 }
    var name by remember { mutableStateOf(profile.name) }
    var gender by remember { mutableIntStateOf(initialGender) }
    var bio by remember { mutableStateOf(profile.author_note) }
    var uploadedAvatar by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { readImageBytes(context, uri) }
                if (data == null) {
                    vm.setError("Не удалось прочитать изображение")
                } else {
                    vm.uploadAvatar(data.first, data.second) { url -> uploadedAvatar = url }
                }
            }
        }
    }

    val trimmedName = name.trim()
    val nameValid = trimmedName.isNotEmpty()
    val hasChanges = trimmedName != profile.name ||
        gender != initialGender ||
        bio != profile.author_note ||
        uploadedAvatar != null
    val canSave = nameValid && hasChanges && !state.saving && !state.uploadingAvatar

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = { if (!state.saving) onDismiss() },
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Редактировать профиль",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !state.saving) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                }
                Spacer(Modifier.height(10.dp))

                // ---- avatar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(
                                url = uploadedAvatar ?: profile.avatar,
                                size = 84.dp,
                                fallbackIcon = Icons.Rounded.Person,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        picker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !state.uploadingAvatar && !state.saving,
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    if (state.uploadingAvatar) {
                                        LoadingIndicator(modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Загрузка…")
                                    } else {
                                        Icon(
                                            Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Загрузить фото")
                                    }
                                }
                                Text(
                                    text = if (uploadedAvatar != null) {
                                        "Новый аватар применится после сохранения"
                                    } else {
                                        "Выберите изображение из галереи"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        if (uploadedAvatar != null && !state.saving) {
                            TextButton(
                                onClick = { uploadedAvatar = null },
                                enabled = !state.uploadingAvatar,
                            ) {
                                Text("Вернуть текущий аватар")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ---- name
                Text(
                    text = "Имя",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                ExpressiveField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "напр. Kamion",
                    singleLine = true,
                    maxLength = 30,
                    showCounter = true,
                )
                if (!nameValid) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Имя не может быть пустым",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // ---- gender
                Text(
                    text = "Гендер",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                val genders = listOf(1 to "Мужской", 2 to "Женский", 3 to "Небинарный")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    genders.forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = gender == value,
                            onClick = { gender = value },
                            enabled = !state.saving,
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = genders.size),
                            icon = {},
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ---- bio
                Text(
                    text = "Био",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                ExpressiveField(
                    value = bio,
                    onValueChange = { bio = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Это будет отображаться в вашем профиле",
                    minLines = 3,
                    maxLines = 8,
                    maxLength = 500,
                    showCounter = true,
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Изменения сохраняются в вашем аккаунте Hi Waifu и сразу появляются здесь и на hiwaifu.com.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                val error = state.error
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.errorContainer,
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                GradientActionButton(
                    text = if (state.saving) "Сохранение…" else "Сохранить",
                    onClick = {
                        vm.save(
                            name = trimmedName,
                            gender = gender,
                            avatar = uploadedAvatar,
                            authorNote = bio,
                            onSaved = onSaved,
                        )
                    },
                    enabled = canSave,
                    loading = state.saving,
                )
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}
