package com.m3waifu.app.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.BuildConfig
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.ui.AppViewModel
import com.m3waifu.app.ui.LANGUAGE_OPTIONS
import com.m3waifu.app.ui.components.RobotRowItem
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.components.formatCount
import com.m3waifu.app.ui.languageLabel
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- profile bots

data class ProfileBotsState(
    /** 0 = own robots, 1 = favorites. */
    val tab: Int = 0,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val items: List<RobotCard> = emptyList(),
    val hasMore: Boolean = false,
    val total: Int = 0,
)

class ProfileBotsViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(ProfileBotsState())
    val state: StateFlow<ProfileBotsState> = _state

    private var job: Job? = null
    private var page = 0

    fun selectTab(tab: Int) {
        if (_state.value.tab != tab) {
            _state.update {
                it.copy(tab = tab, items = emptyList(), error = null, hasMore = false, total = 0)
            }
        }
        load(reset = true)
    }

    /** Reloads the currently selected list from the first page. */
    fun refresh() = load(reset = true)

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        val tab = _state.value.tab
        if (!reset && job?.isActive == true) return
        job?.cancel()
        val reqPage = if (reset) 1 else page + 1
        if (reset) {
            _state.update { it.copy(loading = true, loadingMore = false, error = null) }
        } else {
            _state.update { it.copy(loadingMore = true) }
        }
        job = viewModelScope.launch {
            runCatching {
                if (tab == 0) repo.myRobots(reqPage, PAGE_SIZE) else repo.favoriteRobots(reqPage, PAGE_SIZE)
            }.onSuccess { res ->
                if (_state.value.tab != tab) return@onSuccess
                page = reqPage
                _state.update { st ->
                    val merged = if (reset) res.items else (st.items + res.items).distinctBy { it.robots_id }
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = null,
                        items = merged,
                        hasMore = res.hasMore && res.items.isNotEmpty() && merged.size < res.total.coerceAtLeast(res.items.size),
                        total = maxOf(res.total, merged.size),
                    )
                }
            }.onFailure { e ->
                if (_state.value.tab != tab) return@onFailure
                _state.update { st ->
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = if (st.items.isEmpty()) (e.message ?: "Не удалось загрузить список") else null,
                    )
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}

// ---------------------------------------------------------------- screen

@Composable
fun ProfileScreen(
    appVm: AppViewModel,
    onOpenRobot: (Long) -> Unit = {},
    onCreateRobot: () -> Unit = {},
    onOpenProfile: (Long) -> Unit = {},
) {
    val profile by appVm.profile.collectAsStateWithLifecycle()
    val coins by appVm.coins.collectAsStateWithLifecycle()
    val darkMode by appVm.darkMode.collectAsStateWithLifecycle()
    val dynamicColor by appVm.dynamicColor.collectAsStateWithLifecycle()
    val langMode by appVm.langMode.collectAsStateWithLifecycle()
    val langCode by appVm.langCode.collectAsStateWithLifecycle()
    val message by appVm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmLogout by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var followSheet by remember { mutableStateOf<FollowListKind?>(null) }
    var commentsSheet by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val botsVm: ProfileBotsViewModel = rememberContainerVm(key = "profile_bots") { ProfileBotsViewModel(it.repo) }
    val bots by botsVm.state.collectAsStateWithLifecycle()
    val overviewVm: ProfileOverviewViewModel = rememberContainerVm(key = "profile_overview") {
        ProfileOverviewViewModel(it.repo)
    }
    val overview by overviewVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        appVm.refreshCoins()
        appVm.refreshProfile()
        botsVm.refresh()
    }
    LaunchedEffect(profile?.user_id) {
        overviewVm.refresh()
    }
    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
            appVm.consumeMessage()
        }
    }

    val systemLang = appVm.systemLang()
    val effectiveLang = if (langMode == 0) systemLang else langCode.ifBlank { systemLang }
    val myUserId = profile?.user_id ?: 0L
    val emailText = profile?.email.orEmpty().ifBlank {
        when (profile?.login_type) {
            "guest", "" -> "Гостевой аккаунт"
            else -> "Аккаунт без email"
        }
    }
    val headerSubtitle = buildString {
        append(emailText)
        if (myUserId > 0L) append(" · ID $myUserId")
    }
    val counts = overview.counts
    val profileStats = listOf(
        ProfileStat(
            icon = Icons.Rounded.Person,
            value = counts?.follower_count?.let { formatCount(it.toLong()) } ?: "—",
            label = "Подписки",
            onClick = if (myUserId > 0L) {
                { followSheet = FollowListKind.FOLLOWING }
            } else {
                null
            },
        ),
        ProfileStat(
            icon = Icons.Rounded.Group,
            value = counts?.attention_count?.let { formatCount(it.toLong()) } ?: "—",
            label = "Подписчики",
            onClick = if (myUserId > 0L) {
                { followSheet = FollowListKind.FOLLOWERS }
            } else {
                null
            },
        ),
        ProfileStat(
            icon = Icons.Rounded.ChatBubble,
            value = counts?.robot_comment_count?.let { formatCount(it.toLong()) } ?: "—",
            label = "Комментарии",
            onClick = { commentsSheet = true },
        ),
    )

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(12.dp))

            // ---- account card
            ProfileHeaderCard(
                name = profile?.name?.takeIf { it.isNotBlank() } ?: "Пользователь",
                avatarUrl = profile?.avatar,
                subtitle = headerSubtitle,
                bio = profile?.author_note.orEmpty(),
                stats = profileStats,
                refreshing = overview.loading,
                onRefresh = {
                    appVm.refreshProfile()
                    appVm.refreshCoins()
                    botsVm.refresh()
                    overviewVm.refresh()
                },
            )

            Spacer(Modifier.height(10.dp))

            // ---- coins card
            val energy = coins?.energy_coin ?: profile?.coin ?: 0
            val start = coins?.start_coin ?: profile?.star_coin ?: 0
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(48.dp)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Монеты",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                        Text(
                            text = energy.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPrimaryContainer,
                        )
                        if (start > 0) {
                            Text(
                                text = "Стартовые монеты: $start",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                    IconButton(onClick = { appVm.refreshCoins() }) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Обновить баланс",
                            tint = colors.onPrimaryContainer,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Баланс синхронизируется с вашим аккаунтом hiwaifu.com. Монеты тратятся на сообщения платным моделям и другие функции сервиса.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            // ---- my robots & favorites
            Spacer(Modifier.height(18.dp))
            SectionTitle(
                text = "Мои персонажи",
                modifier = Modifier.padding(horizontal = 2.dp),
                trailing = {
                    FilledTonalButton(
                        onClick = onCreateRobot,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Создать", maxLines = 1)
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(12.dp)) {
                    val tabs = listOf("Мои боты", "Избранное")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = bots.tab == index,
                                onClick = { botsVm.selectTab(index) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                                icon = {},
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    when {
                        bots.loading && bots.items.isEmpty() -> Box(
                            Modifier.fillMaxWidth().height(110.dp),
                            contentAlignment = Alignment.Center,
                        ) { LoadingIndicator(modifier = Modifier.size(32.dp)) }

                        bots.error != null && bots.items.isEmpty() -> Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = bots.error ?: "Ошибка",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.error,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { botsVm.refresh() }) { Text("Повторить") }
                        }

                        bots.items.isEmpty() -> Text(
                            text = if (bots.tab == 0) {
                                "Вы ещё не создавали персонажей. Нажмите «Создать», чтобы придумать своего бота — или клонируйте чужого по ID."
                            } else {
                                "В избранном пока пусто. Откройте персонажа и нажмите на сердечко, чтобы сохранить его здесь."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                        )

                        else -> {
                            bots.items.forEachIndexed { index, card ->
                                if (index > 0) Spacer(Modifier.height(8.dp))
                                RobotRowItem(card = card, onClick = { onOpenRobot(card.robots_id) })
                            }
                            if (bots.loadingMore) {
                                Box(
                                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) { LoadingIndicator(modifier = Modifier.size(26.dp)) }
                            } else if (bots.hasMore) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = { botsVm.loadMore() }) { Text("Загрузить ещё") }
                                }
                            }
                        }
                    }
                }
            }

            // ---- language & translation
            Spacer(Modifier.height(18.dp))
            SectionTitle("Язык и перевод", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Surface(
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Язык общения и перевода",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (langMode == 0) {
                                        "Как в системе · ${languageLabel(effectiveLang)}"
                                    } else {
                                        languageLabel(effectiveLang)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Персонажи отвечают на выбранном языке, а входящие сообщения автоматически переводятся на него. " +
                            "Режим «Как в системе» берёт язык устройства (сейчас: ${languageLabel(systemLang)}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("Оформление", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Тема приложения",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val options = listOf("Система", "Светлая", "Тёмная")
                        options.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = darkMode == index,
                                onClick = { appVm.setDarkMode(index) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                icon = {},
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            when (darkMode) {
                                1 -> Icons.Rounded.LightMode
                                2 -> Icons.Rounded.DarkMode
                                else -> Icons.Rounded.SettingsBrightness
                            },
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (darkMode) {
                                1 -> "Всегда светлая тема"
                                2 -> "Всегда тёмная тема"
                                else -> "Тема следует настройке системы"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Цвета обоев Android",
                        subtitle = "Material You подбирает палитру под обои. Работает на Android 12+; иначе используется фирменная фиолетово-розовая тема.",
                        checked = dynamicColor,
                        onCheckedChange = { appVm.setDynamicColor(it) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("Контент", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    SwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Контент 18+ (NSFW)",
                        subtitle = "Разрешить NSFW-персонажей в поиске и рекомендациях. Настройка сохраняется в вашем аккаунте.",
                        checked = (profile?.nsfw ?: 0) > 0,
                        onCheckedChange = { appVm.setNsfw(if (it) 1 else 0) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("О приложении", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "M3 Waifu ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Неофициальный клиент hiwaifu.com на Kotlin и Jetpack Compose с Material 3 Expressive. " +
                            "В приложении нет рекламы и сторонних трекеров. Аккаунт, персонажи и переписка хранятся на серверах hiwaifu.com.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { confirmLogout = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorContainer,
                    contentColor = colors.onErrorContainer,
                ),
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Выйти из аккаунта", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Вход выполнен через официальный API hiwaifu.com. Приложение не содержит рекламных SDK.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(28.dp))
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
        )
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            langMode = langMode,
            selectedCode = effectiveLang,
            systemLang = systemLang,
            onSelect = { mode, code ->
                showLanguagePicker = false
                appVm.setLanguage(mode, code)
            },
            onDismiss = { showLanguagePicker = false },
        )
    }

    if (confirmLogout) {
        val isGuest = profile?.login_type == "guest" || profile?.email.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            icon = { Icon(Icons.Rounded.Logout, contentDescription = null) },
            title = { Text("Выйти из аккаунта?") },
            text = {
                Text(
                    if (isGuest) {
                        "Вы вошли как гость. После выхода этот гостевой аккаунт и его переписка останутся на сервере, " +
                            "но войти в них снова с этого устройства будет нельзя — новый гостевой аккаунт будет создан с нуля."
                    } else {
                        "Чтобы снова войти, понадобятся email, пароль и код с картинки."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        appVm.logout()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Отмена") }
            },
        )
    }

    val sheetKind = followSheet
    if (sheetKind != null && myUserId > 0L) {
        FollowListSheet(
            kind = sheetKind,
            targetUserId = myUserId,
            onDismiss = { followSheet = null },
            onOpenProfile = { id ->
                followSheet = null
                if (id > 0L) onOpenProfile(id)
            },
        )
    }

    if (commentsSheet) {
        UserCommentsSheet(
            onDismiss = { commentsSheet = false },
            onOpenRobot = { robotId ->
                commentsSheet = false
                if (robotId > 0L) onOpenRobot(robotId)
            },
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    langMode: Int,
    selectedCode: String,
    systemLang: String,
    onSelect: (mode: Int, code: String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Язык общения и перевода") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(0, systemLang) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = langMode == 0, onClick = null)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Как в системе", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Язык устройства: ${languageLabel(systemLang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "Выбрать язык вручную",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp),
                )
                LANGUAGE_OPTIONS.forEach { option ->
                    val selected = langMode == 1 && selectedCode == option.code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(1, option.code) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
