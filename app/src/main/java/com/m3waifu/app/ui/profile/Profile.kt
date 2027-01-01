package com.m3waifu.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.ui.AppViewModel
import com.m3waifu.app.ui.components.RobotRowItem
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.components.formatCount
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
    var followSheet by remember { mutableStateOf<FollowListKind?>(null) }
    var commentsSheet by remember { mutableStateOf(false) }
    var editSheet by remember { mutableStateOf(false) }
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
                action = profile?.let {
                    {
                        OutlinedButton(
                            onClick = { editSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Редактировать профиль")
                        }
                    }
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

        }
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

    val editProfile = profile
    if (editSheet && editProfile != null) {
        ProfileEditSheet(
            profile = editProfile,
            onDismiss = { editSheet = false },
            onSaved = { updated ->
                appVm.onProfileEdited(updated)
                overviewVm.refresh()
                editSheet = false
            },
        )
    }
}
