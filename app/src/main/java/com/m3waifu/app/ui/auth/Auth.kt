package com.m3waifu.app.ui.auth

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.CaptchaData
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.UserProfile
import com.m3waifu.app.ui.AppViewModel
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val captcha: CaptchaData? = null,
    val captchaLoading: Boolean = false,
    val user: UserProfile? = null,
)

class AuthViewModel(private val repo: HiWaifuRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    fun loginGuest() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { repo.loginAsGuest() }
                .onSuccess { u -> _state.update { it.copy(loading = false, user = u) } }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Не удалось войти") }
                }
        }
    }

    fun loadCaptcha() {
        if (_state.value.captchaLoading) return
        _state.update { it.copy(captchaLoading = true) }
        viewModelScope.launch {
            runCatching { repo.fetchCaptcha() }
                .onSuccess { c -> _state.update { it.copy(captcha = c, captchaLoading = false) } }
                .onFailure { e ->
                    _state.update {
                        it.copy(captchaLoading = false, error = e.message ?: "Не удалось загрузить капчу")
                    }
                }
        }
    }

    fun loginWithEmail(email: String, password: String, code: String) {
        val s = _state.value
        if (s.loading) return
        val key = s.captcha?.key.orEmpty()
        val problem = when {
            email.isBlank() || password.isEmpty() -> "Введите email и пароль"
            key.isBlank() -> {
                loadCaptcha()
                "Капча ещё не загружена. Введите код с новой картинки."
            }

            code.trim().length != 4 -> "Код с картинки состоит из 4 символов"
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { repo.loginWithEmail(email, password, key, code) }
                .onSuccess { u -> _state.update { it.copy(loading = false, user = u) } }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = e.message ?: "Не удалось войти",
                            captcha = null,
                        )
                    }
                    loadCaptcha()
                }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    /**
     * Clears the one-shot "logged in" result. Must be called right after it is handed to AppViewModel,
     * otherwise returning to the auth screen after logout would immediately sign the old user back in.
     */
    fun consumeUser() {
        _state.update { it.copy(user = null, error = null) }
    }
}

private fun decodeCaptcha(base64: String): android.graphics.Bitmap? {
    return runCatching {
        val raw = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(raw, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

@Composable
fun AuthScreen(appVm: AppViewModel) {
    val vm: AuthViewModel = rememberContainerVm { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val appMessage by appVm.message.collectAsStateWithLifecycle()

    LaunchedEffect(state.user) {
        val user = state.user
        if (user != null) {
            vm.consumeUser()
            appVm.onLoggedIn(user)
        }
    }

    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = guest, 1 = email
    LaunchedEffect(mode) {
        if (mode == 1 && state.captcha == null) vm.loadCaptcha()
    }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.primaryContainer.copy(alpha = 0.85f),
                        colors.surface,
                        colors.surface,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(36.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(64.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "M3 Waifu",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "Твой AI-компаньон · без рекламы",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = {
                        mode = 0
                        vm.clearError()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text("Быстрый старт") },
                )
                SegmentedButton(
                    selected = mode == 1,
                    onClick = {
                        mode = 1
                        vm.clearError()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("Вход по email") },
                )
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
                tonalElevation = 1.dp,
            ) {
                Column(Modifier.padding(20.dp)) {
                    if (mode == 0) {
                        Text(
                            text = "Гостевой аккаунт",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Аккаунт создаётся автоматически за пару секунд — не нужны почта и пароль. " +
                                "Вы сразу сможете выбирать персонажей и общаться с ними.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { vm.loginGuest() },
                            enabled = !state.loading,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            if (state.loading) {
                                LoadingIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = colors.onPrimary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Вхожу…")
                            } else {
                                Text("Начать как гость", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Войти в существующий аккаунт можно по email на соседней вкладке.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    } else {
                        EmailLoginForm(
                            loading = state.loading,
                            captcha = state.captcha,
                            captchaLoading = state.captchaLoading,
                            onRefreshCaptcha = { vm.loadCaptcha() },
                            onSubmit = { email, password, code -> vm.loginWithEmail(email, password, code) },
                            onClearError = { vm.clearError() },
                        )
                    }

                    val err = state.error ?: appMessage
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            onClick = {
                                vm.clearError()
                                if (appMessage != null) appVm.consumeMessage()
                            },
                            shape = MaterialTheme.shapes.large,
                            color = colors.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = colors.onErrorContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "M3 Waifu — неофициальный клиент hiwaifu.com. Вход выполняется через официальный API сервиса, " +
                    "а регистрация нового аккаунта по email доступна на сайте hiwaifu.com.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EmailLoginForm(
    loading: Boolean,
    captcha: CaptchaData?,
    captchaLoading: Boolean,
    onRefreshCaptcha: () -> Unit,
    onSubmit: (email: String, password: String, code: String) -> Unit,
    onClearError: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme

    fun submit() {
        focus.clearFocus()
        onSubmit(email, password, code)
    }

    Column {
        Text(
            text = "Вход по email",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onClearError()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Email") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onClearError()
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Пароль") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль",
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = code,
                onValueChange = {
                    code = it.filter { ch -> !ch.isWhitespace() }.take(4)
                    onClearError()
                },
                modifier = Modifier.weight(1f),
                label = { Text("Код с картинки") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            Spacer(Modifier.width(10.dp))
            Surface(
                onClick = onRefreshCaptcha,
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHighest,
                modifier = Modifier.width(132.dp).height(56.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val bmp = remember(captcha?.base64) { captcha?.base64?.let { decodeCaptcha(it) } }
                    when {
                        captchaLoading || captcha == null -> LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.onSurfaceVariant,
                        )

                        bmp != null -> Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Капча. Нажмите, чтобы обновить",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                        )

                        else -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = colors.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Обновить",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Нажмите на картинку, чтобы получить новый код.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { submit() },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            if (loading) {
                LoadingIndicator(modifier = Modifier.size(22.dp), color = colors.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text("Вхожу…")
            } else {
                Text("Войти", style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Text(
                text = "Забыли пароль или нет аккаунта? Восстановление и регистрация — на сайте hiwaifu.com.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
