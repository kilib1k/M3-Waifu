package com.m3waifu.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.FollowListPage
import com.m3waifu.app.data.FollowUser
import com.m3waifu.app.data.FollowerCount
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.data.UserCommentItem
import com.m3waifu.app.data.UserProfileInfo
import com.m3waifu.app.ui.AppViewModel
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.RobotRowItem
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.components.formatCount
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

// ---------------------------------------------------------------- shared profile UI

data class ProfileStat(
    val icon: ImageVector,
    val value: String,
    val label: String,
    val enabled: Boolean = true,
    val onClick: (() -> Unit)? = null,
)

@Composable
fun ProfileHeaderCard(
    name: String,
    avatarUrl: String?,
    subtitle: String,
    bio: String,
    stats: List<ProfileStat>,
    modifier: Modifier = Modifier,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(
                    url = avatarUrl,
                    size = 76.dp,
                    fallbackIcon = Icons.Rounded.Person,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name.ifBlank { "Пользователь" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onRefresh != null) {
                    IconButton(onClick = onRefresh, enabled = !refreshing) {
                        if (refreshing) {
                            LoadingIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.primary,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить профиль")
                        }
                    }
                }
            }

            if (bio.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerHigh,
                ) {
                    Text(
                        text = bio.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            if (stats.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stats.forEach { stat ->
                        ProfileStatTile(stat = stat, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}

@Composable
private fun ProfileStatTile(stat: ProfileStat, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val clickModifier = if (stat.onClick != null && stat.enabled) {
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { stat.onClick.invoke() }
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.then(clickModifier),
        shape = RoundedCornerShape(18.dp),
        color = if (stat.enabled) colors.surfaceContainerHigh else colors.surfaceContainerHigh.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = stat.icon,
                    contentDescription = null,
                    tint = if (stat.enabled) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stat.value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (stat.enabled) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = stat.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ---------------------------------------------------------------- followers / following list

enum class FollowListKind { FOLLOWING, FOLLOWERS }

data class FollowListState(
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val items: List<FollowUser> = emptyList(),
    val hasMore: Boolean = false,
)

class FollowListViewModel(
    private val repo: HiWaifuRepository,
    private val targetUserId: Long,
    private val kind: FollowListKind,
) : ViewModel() {

    private val _state = MutableStateFlow(FollowListState())
    val state: StateFlow<FollowListState> = _state

    private var job: Job? = null
    private var page = 0
    private var cursor: Long? = null

    fun refresh() {
        job?.cancel()
        page = 0
        cursor = null
        _state.value = FollowListState(loading = true)
        load(reset = true)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        val reqPage = if (reset) 1 else page + 1
        val reqCursor = if (reset) null else cursor
        if (!reset && (reqCursor == null || job?.isActive == true)) return
        if (reset) {
            if (job?.isActive != true) _state.update { it.copy(loading = true, loadingMore = false, error = null) }
        } else {
            _state.update { it.copy(loadingMore = true, error = null) }
        }
        job = viewModelScope.launch {
            runCatching {
                if (kind == FollowListKind.FOLLOWING) {
                    repo.followingList(targetUserId, reqPage, PAGE_SIZE, reqCursor)
                } else {
                    repo.fanUsers(targetUserId, reqPage, PAGE_SIZE, reqCursor)
                }
            }.onSuccess { res: FollowListPage ->
                page = reqPage
                cursor = res.nextCursor
                _state.update { st ->
                    val merged = if (reset) res.items else (st.items + res.items).distinctBy { it.user_id }
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = null,
                        items = merged,
                        hasMore = res.hasMore && res.items.isNotEmpty() &&
                            res.nextCursor != null && res.nextCursor != reqCursor,
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update { st ->
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = e.message ?: "Не удалось загрузить список",
                    )
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 15
    }
}

@Composable
fun FollowListSheet(
    kind: FollowListKind,
    targetUserId: Long,
    onDismiss: () -> Unit,
    onOpenProfile: (Long) -> Unit,
) {
    val vm: FollowListViewModel = rememberContainerVm(key = "follow_list_${kind.name}_$targetUserId") {
        FollowListViewModel(it.repo, targetUserId, kind)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refresh() }

    val colors = MaterialTheme.colorScheme
    val title = if (kind == FollowListKind.FOLLOWING) "Подписки" else "Подписчики"
    val icon = if (kind == FollowListKind.FOLLOWING) Icons.Rounded.PersonAdd else Icons.Rounded.Group
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        state.loading && state.items.isEmpty() -> {
                            LoadingBox(Modifier.align(Alignment.Center))
                        }

                        state.items.isEmpty() && state.error != null -> {
                            MessageState(
                                icon = Icons.Rounded.CloudOff,
                                title = "Не удалось загрузить список",
                                subtitle = state.error,
                                actionText = "Повторить",
                                onAction = { vm.refresh() },
                                primaryAction = true,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        state.items.isEmpty() -> {
                            MessageState(
                                icon = icon,
                                title = if (kind == FollowListKind.FOLLOWING) "Подписок пока нет"
                                else "Подписчиков пока нет",
                                subtitle = if (kind == FollowListKind.FOLLOWING) {
                                    "Пользователь пока ни на кого не подписан."
                                } else {
                                    "На этого пользователя ещё никто не подписан."
                                },
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(
                                    items = state.items,
                                    key = { index, user -> "follow_${user.id}_${user.user_id}_$index" },
                                ) { _, user ->
                                    FollowUserRow(
                                        user = user,
                                        onClick = {
                                            if (user.user_id > 0L) {
                                                onDismiss()
                                                onOpenProfile(user.user_id)
                                            }
                                        },
                                    )
                                }
                                when {
                                    state.loadingMore -> item(key = "follow_loading_more") {
                                        Box(
                                            Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            LoadingIndicator(modifier = Modifier.size(24.dp), color = colors.primary)
                                        }
                                    }

                                    state.error != null -> item(key = "follow_error_more") {
                                        Column(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = state.error ?: "Ошибка",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.error,
                                                textAlign = TextAlign.Center,
                                            )
                                            TextButton(onClick = { vm.loadMore() }) { Text("Повторить") }
                                        }
                                    }

                                    state.hasMore -> item(key = "follow_more") {
                                        Box(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TextButton(onClick = { vm.loadMore() }) { Text("Загрузить ещё") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUserRow(user: FollowUser, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(url = user.avatar, size = 46.dp, fallbackIcon = Icons.Rounded.Person)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = user.name.ifBlank { "Пользователь" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val note = user.author_note?.trim().orEmpty()
                if (note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- own comments list

data class UserCommentsState(
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val items: List<UserCommentItem> = emptyList(),
    val hasMore: Boolean = false,
)

class UserCommentsViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(UserCommentsState())
    val state: StateFlow<UserCommentsState> = _state

    private var job: Job? = null
    private var page = 0

    fun refresh() {
        job?.cancel()
        page = 0
        _state.value = UserCommentsState(loading = true)
        load(reset = true)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        val reqPage = if (reset) 1 else page + 1
        if (!reset && job?.isActive == true) return
        if (reset) {
            if (job?.isActive != true) _state.update { it.copy(loading = true, loadingMore = false, error = null) }
        } else {
            _state.update { it.copy(loadingMore = true, error = null) }
        }
        job = viewModelScope.launch {
            runCatching { repo.myComments(reqPage, PAGE_SIZE) }.onSuccess { res ->
                page = reqPage
                _state.update { st ->
                    val merged = if (reset) res else (st.items + res).distinctBy {
                        if (it.id > 0L) it.id else "${it.robot_id}_${it.content}_${it.status}"
                    }
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = null,
                        items = merged,
                        hasMore = res.size >= PAGE_SIZE,
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update { st ->
                    st.copy(
                        loading = false,
                        loadingMore = false,
                        error = e.message ?: "Не удалось загрузить комментарии",
                    )
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 15
    }
}

@Composable
fun UserCommentsSheet(
    onDismiss: () -> Unit,
    onOpenRobot: (Long) -> Unit,
) {
    val vm: UserCommentsViewModel = rememberContainerVm(key = "user_comments") { UserCommentsViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refresh() }

    val colors = MaterialTheme.colorScheme
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Мои комментарии",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    when {
                        state.loading && state.items.isEmpty() -> {
                            LoadingBox(Modifier.align(Alignment.Center))
                        }

                        state.items.isEmpty() && state.error != null -> {
                            MessageState(
                                icon = Icons.Rounded.CloudOff,
                                title = "Не удалось загрузить комментарии",
                                subtitle = state.error,
                                actionText = "Повторить",
                                onAction = { vm.refresh() },
                                primaryAction = true,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        state.items.isEmpty() -> {
                            MessageState(
                                icon = Icons.Rounded.Forum,
                                title = "Комментариев пока нет",
                                subtitle = "Ваши комментарии к персонажам появятся здесь.",
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(
                                    items = state.items,
                                    key = { index, item -> "my_comment_${item.id}_$index" },
                                ) { _, item ->
                                    UserCommentRow(
                                        item = item,
                                        onClick = {
                                            if (item.robot_id > 0L) {
                                                onDismiss()
                                                onOpenRobot(item.robot_id)
                                            }
                                        },
                                    )
                                }
                                when {
                                    state.loadingMore -> item(key = "comments_loading_more") {
                                        Box(
                                            Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            LoadingIndicator(modifier = Modifier.size(24.dp), color = colors.primary)
                                        }
                                    }

                                    state.error != null -> item(key = "comments_error_more") {
                                        Column(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = state.error ?: "Ошибка",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.error,
                                                textAlign = TextAlign.Center,
                                            )
                                            TextButton(onClick = { vm.loadMore() }) { Text("Повторить") }
                                        }
                                    }

                                    state.hasMore -> item(key = "comments_more") {
                                        Box(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TextButton(onClick = { vm.loadMore() }) { Text("Загрузить ещё") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserCommentRow(item: UserCommentItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val robotName = item.robot?.robot_name?.takeIf { it.isNotBlank() }
        ?: if (item.robot_id > 0L) "Персонаж #${item.robot_id}" else "Персонаж"
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Avatar(
                url = item.robot?.avatar,
                size = 46.dp,
                fallbackIcon = Icons.Rounded.SmartToy,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = robotName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.status == 0) {
                        Spacer(Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = colors.errorContainer) {
                            Text(
                                text = "Удалён",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (item.content.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.content.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- own-profile overview counters

data class ProfileOverviewState(
    val loading: Boolean = false,
    val counts: FollowerCount? = null,
    val error: String? = null,
)

class ProfileOverviewViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(ProfileOverviewState())
    val state: StateFlow<ProfileOverviewState> = _state

    private var job: Job? = null

    fun refresh() {
        job?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            val countsRes = runCatching { repo.selfCounts() }
            val counts = countsRes.getOrNull() ?: _state.value.counts
            val error = if (countsRes.isFailure) {
                countsRes.exceptionOrNull()?.message ?: "Не удалось загрузить статистику"
            } else {
                null
            }
            _state.update {
                it.copy(
                    loading = false,
                    counts = counts,
                    error = error,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- other user's profile screen

data class UserProfileUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val info: UserProfileInfo? = null,
    val counts: FollowerCount? = null,
    val followBusy: Boolean = false,
    val message: String? = null,
    val robotsLoading: Boolean = false,
    val robotsLoadingMore: Boolean = false,
    val robotsError: String? = null,
    val robots: List<RobotCard> = emptyList(),
    val robotsHasMore: Boolean = false,
    val robotsTotal: Int = 0,
)

class UserProfileViewModel(
    private val repo: HiWaifuRepository,
    private val userId: Long,
) : ViewModel() {

    private val isSelf: Boolean = userId > 0L && userId == repo.store.uid
    private val _state = MutableStateFlow(UserProfileUiState())
    val state: StateFlow<UserProfileUiState> = _state

    private var infoJob: Job? = null
    private var robotsJob: Job? = null
    private var followJob: Job? = null
    private var robotsPage = 0

    init {
        refresh()
    }

    fun refresh() {
        infoJob?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        infoJob = viewModelScope.launch {
            runCatching { repo.userProfileInfo(userId) }.onSuccess { info ->
                var counts: FollowerCount? = _state.value.counts
                if (isSelf) {
                    counts = runCatching { repo.selfCounts() }.getOrNull() ?: counts
                }
                _state.update {
                    it.copy(loading = false, error = null, info = info, counts = counts)
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось загрузить профиль",
                    )
                }
            }
        }
        refreshRobots()
    }

    fun refreshRobots() {
        robotsJob?.cancel()
        robotsPage = 0
        _state.update {
            it.copy(
                robotsLoading = true,
                robotsLoadingMore = false,
                robotsError = null,
                robots = emptyList(),
                robotsHasMore = false,
                robotsTotal = 0,
            )
        }
        robotsJob = viewModelScope.launch {
            runCatching { repo.otherUserRobots(userId, 1, ROBOTS_PAGE_SIZE) }.onSuccess { res ->
                robotsPage = 1
                _state.update { st ->
                    st.copy(
                        robotsLoading = false,
                        robotsError = null,
                        robots = res.items,
                        robotsHasMore = res.hasMore && res.items.isNotEmpty(),
                        robotsTotal = res.total,
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(
                        robotsLoading = false,
                        robotsError = e.message ?: "Не удалось загрузить персонажей",
                    )
                }
            }
        }
    }

    fun loadMoreRobots() {
        val st = _state.value
        if (st.robotsLoading || st.robotsLoadingMore || !st.robotsHasMore) return
        val nextPage = robotsPage + 1
        _state.update { it.copy(robotsLoadingMore = true, robotsError = null) }
        robotsJob = viewModelScope.launch {
            runCatching { repo.otherUserRobots(userId, nextPage, ROBOTS_PAGE_SIZE) }.onSuccess { res ->
                val merged = (_state.value.robots + res.items).distinctBy { it.robots_id }
                robotsPage = nextPage
                _state.update { s ->
                    s.copy(
                        robotsLoadingMore = false,
                        robotsError = null,
                        robots = merged,
                        robotsHasMore = res.hasMore && res.items.isNotEmpty(),
                        robotsTotal = maxOf(res.total, merged.size),
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(
                        robotsLoadingMore = false,
                        robotsError = e.message ?: "Не удалось загрузить персонажей",
                    )
                }
            }
        }
    }

    fun toggleFollow() {
        val info = _state.value.info ?: return
        if (isSelf || _state.value.followBusy) return
        val wasFollowed = info.followed
        val nextFollowed = !wasFollowed
        val optimistic = info.copy(
            is_follow = JsonPrimitive(nextFollowed),
            fans_num = (info.fans_num + if (nextFollowed) 1 else -1).coerceAtLeast(0),
        )
        _state.update { it.copy(info = optimistic, followBusy = true) }
        followJob?.cancel()
        followJob = viewModelScope.launch {
            runCatching {
                if (nextFollowed) repo.followUser(userId) else repo.unfollowUser(userId)
            }.onSuccess {
                _state.update { it.copy(followBusy = false) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update {
                    it.copy(
                        info = info,
                        followBusy = false,
                        message = e.message ?: "Не удалось изменить подписку",
                    )
                }
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    companion object {
        const val ROBOTS_PAGE_SIZE = 20
    }
}

@Composable
fun UserProfileScreen(
    userId: Long,
    currentUserId: Long,
    appVm: AppViewModel,
    onBack: () -> Unit,
    onOpenRobot: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit,
) {
    val vm: UserProfileViewModel = rememberContainerVm(key = "user_profile_$userId") {
        UserProfileViewModel(it.repo, userId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val appProfile by appVm.profile.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val snackbar = remember { SnackbarHostState() }
    val isSelf = userId > 0L && userId == currentUserId
    var followSheet by remember { mutableStateOf<FollowListKind?>(null) }
    var commentsSheet by remember { mutableStateOf(false) }
    var editSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    Box(Modifier.fillMaxSize().background(colors.surface)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                }
                Text(
                    text = if (isSelf) "Мой профиль" else "Профиль",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.refresh() }, enabled = !state.loading) {
                    if (state.loading) {
                        LoadingIndicator(modifier = Modifier.size(20.dp), color = colors.primary)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить профиль")
                    }
                }
            }

            when {
                state.loading && state.info == null -> {
                    LoadingBox(Modifier.fillMaxSize())
                }

                state.info == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        MessageState(
                            icon = Icons.Rounded.CloudOff,
                            title = "Не удалось загрузить профиль",
                            subtitle = state.error,
                            actionText = "Повторить",
                            onAction = { vm.refresh() },
                            primaryAction = true,
                        )
                    }
                }

                else -> {
                    val info = state.info!!
                    val stats = if (isSelf) {
                        val c = state.counts
                        listOf(
                            ProfileStat(
                                icon = Icons.Rounded.Person,
                                value = c?.follower_count?.let { formatCount(it.toLong()) } ?: "—",
                                label = "Подписки",
                                onClick = { followSheet = FollowListKind.FOLLOWING },
                            ),
                            ProfileStat(
                                icon = Icons.Rounded.Group,
                                value = c?.attention_count?.let { formatCount(it.toLong()) } ?: "—",
                                label = "Подписчики",
                                onClick = { followSheet = FollowListKind.FOLLOWERS },
                            ),
                            ProfileStat(
                                icon = Icons.Rounded.ChatBubble,
                                value = c?.robot_comment_count?.let { formatCount(it.toLong()) } ?: "—",
                                label = "Комментарии",
                                onClick = { commentsSheet = true },
                            ),
                        )
                    } else {
                        listOf(
                            ProfileStat(
                                icon = Icons.Rounded.Person,
                                value = if (info.showsFollows) formatCount(info.follow_num.toLong()) else "—",
                                label = "Подписки",
                                enabled = info.showsFollows,
                                onClick = if (info.showsFollows) {
                                    { followSheet = FollowListKind.FOLLOWING }
                                } else {
                                    null
                                },
                            ),
                            ProfileStat(
                                icon = Icons.Rounded.Group,
                                value = if (info.showsFans) formatCount(info.fans_num.toLong()) else "—",
                                label = "Подписчики",
                                enabled = info.showsFans,
                                onClick = if (info.showsFans) {
                                    { followSheet = FollowListKind.FOLLOWERS }
                                } else {
                                    null
                                },
                            ),
                            ProfileStat(
                                icon = Icons.Rounded.SmartToy,
                                value = formatCount(info.robot_num.toLong()),
                                label = "Персонажи",
                            ),
                        )
                    }

                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "profile_header") {
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    ProfileHeaderCard(
                                        name = info.username.ifBlank { "Пользователь" },
                                        avatarUrl = info.avatar,
                                        subtitle = "ID ${info.user_id}",
                                        bio = info.author_note,
                                        stats = stats,
                                        action = if (isSelf) {
                                            {
                                                OutlinedButton(
                                                    onClick = { editSheet = true },
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Редактировать профиль")
                                                }
                                            }
                                        } else {
                                            {
                                                FollowToggleButton(
                                                    followed = info.followed,
                                                    busy = state.followBusy,
                                                    onClick = { vm.toggleFollow() },
                                                )
                                            }
                                        },
                                    )
                                    if (!isSelf) {
                                        val extra = buildList {
                                            if (info.like_num > 0) add("Лайков: ${formatCount(info.like_num.toLong())}")
                                            if (info.story_num > 0) add("Историй: ${formatCount(info.story_num.toLong())}")
                                        }
                                        if (extra.isNotEmpty()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = extra.joinToString(" · "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "robots_title") {
                                SectionTitle(
                                    text = if (isSelf) "Публичные персонажи" else "Персонажи",
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }

                            when {
                                state.robotsLoading && state.robots.isEmpty() -> item(key = "robots_loading") {
                                    Box(
                                        Modifier.fillMaxWidth().height(110.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LoadingIndicator(modifier = Modifier.size(32.dp), color = colors.primary)
                                    }
                                }

                                state.robotsError != null && state.robots.isEmpty() -> item(key = "robots_error") {
                                    Column(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = state.robotsError ?: "Ошибка",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.error,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        TextButton(onClick = { vm.refreshRobots() }) { Text("Повторить") }
                                    }
                                }

                                state.robots.isEmpty() -> item(key = "robots_empty") {
                                    Text(
                                        text = if (isSelf) {
                                            "У вас пока нет публичных персонажей."
                                        } else {
                                            "У пользователя пока нет публичных персонажей."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    )
                                }

                                else -> {
                                    itemsIndexed(
                                        items = state.robots,
                                        key = { _, card -> "profile_robot_${card.robots_id}" },
                                    ) { _, card ->
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            RobotRowItem(
                                                card = card,
                                                onClick = { onOpenRobot(card.robots_id) },
                                            )
                                        }
                                    }
                                    when {
                                        state.robotsLoadingMore -> item(key = "robots_more_loading") {
                                            Box(
                                                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                LoadingIndicator(modifier = Modifier.size(26.dp), color = colors.primary)
                                            }
                                        }

                                        state.robotsError != null -> item(key = "robots_more_error") {
                                            Column(
                                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = state.robotsError ?: "Ошибка",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.error,
                                                    textAlign = TextAlign.Center,
                                                )
                                                TextButton(onClick = { vm.loadMoreRobots() }) { Text("Повторить") }
                                            }
                                        }

                                        state.robotsHasMore -> item(key = "robots_more") {
                                            Box(
                                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                TextButton(onClick = { vm.loadMoreRobots() }) { Text("Загрузить ещё") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
        )
    }

    followSheet?.let { kind ->
        FollowListSheet(
            kind = kind,
            targetUserId = userId,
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
                onOpenRobot(robotId)
            },
        )
    }

    val editProfile = appProfile
    if (editSheet && isSelf && editProfile != null) {
        ProfileEditSheet(
            profile = editProfile,
            onDismiss = { editSheet = false },
            onSaved = { updated ->
                appVm.onProfileEdited(updated)
                vm.refresh()
                editSheet = false
            },
        )
    }
}

@Composable
private fun FollowToggleButton(
    followed: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    if (followed) {
        OutlinedButton(
            onClick = onClick,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            if (busy) {
                LoadingIndicator(modifier = Modifier.size(18.dp), color = LocalContentColor.current)
            } else {
                Icon(Icons.Rounded.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (busy) "Отписываемся…" else "Отписаться")
        }
    } else {
        Button(
            onClick = onClick,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            if (busy) {
                LoadingIndicator(modifier = Modifier.size(18.dp), color = LocalContentColor.current)
            } else {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(if (busy) "Подписываемся…" else "Подписаться")
        }
    }
}
