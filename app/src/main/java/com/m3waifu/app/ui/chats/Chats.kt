package com.m3waifu.app.ui.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.SessionListItem
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.formatShortDateTime
import com.m3waifu.app.ui.components.plainPreview
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val sessions: List<SessionListItem> = emptyList(),
    val message: String? = null,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
)

class ChatsViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(ChatsUiState())
    val state: StateFlow<ChatsUiState> = _state

    private var loadJob: Job? = null
    private var moreJob: Job? = null
    private var page = 1

    init {
        fetch(asRefresh = false)
    }

    private fun sorted(list: List<SessionListItem>): List<SessionListItem> =
        list.sortedWith(
            compareByDescending<SessionListItem> { it.pinned > 0 }
                .thenByDescending { it.last_time }
                .thenByDescending { it.id },
        )

    private fun fetch(asRefresh: Boolean) {
        if (loadJob?.isActive == true) return
        val firstLoad = _state.value.sessions.isEmpty()
        _state.update {
            if (asRefresh) it.copy(refreshing = true)
            else it.copy(loading = firstLoad, error = if (firstLoad) null else it.error)
        }
        loadJob = viewModelScope.launch {
            runCatching { repo.sessionPage(1, PAGE_SIZE) }
                .onSuccess { list ->
                    page = 1
                    moreJob?.cancel()
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = null,
                            sessions = sorted(list),
                            loadingMore = false,
                            endReached = list.size < PAGE_SIZE,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        val msg = e.message ?: "Не удалось загрузить чаты"
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = if (it.sessions.isEmpty()) msg else it.error,
                            message = if (it.sessions.isNotEmpty()) msg else it.message,
                        )
                    }
                }
        }
    }

    fun refresh() = fetch(asRefresh = true)

    fun retry() = fetch(asRefresh = false)

    /** Called every time the Chats tab becomes visible again. */
    fun onEnter() = fetch(asRefresh = false)

    /** Loads the next page of chats when the user scrolls to the bottom of the list. */
    fun loadMore() {
        val s = _state.value
        if (s.loading || s.refreshing || s.loadingMore || s.endReached) return
        if (s.sessions.isEmpty()) return
        if (moreJob?.isActive == true) return
        _state.update { it.copy(loadingMore = true) }
        val nextPage = page + 1
        moreJob = viewModelScope.launch {
            runCatching { repo.sessionPage(nextPage, PAGE_SIZE) }
                .onSuccess { more ->
                    if (more.isEmpty()) {
                        _state.update { it.copy(loadingMore = false, endReached = true) }
                    } else {
                        page = nextPage
                        _state.update { st ->
                            val existing = st.sessions.map { it.id }.toHashSet()
                            val fresh = more.filter { existing.add(it.id) }
                            st.copy(
                                loadingMore = false,
                                sessions = sorted(st.sessions + fresh),
                                endReached = more.size < PAGE_SIZE || fresh.isEmpty(),
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            loadingMore = false,
                            message = e.message ?: "Не удалось загрузить ещё чаты",
                        )
                    }
                }
        }
    }

    fun rename(id: Long, newName: String) {
        val name = newName.trim()
        if (name.isEmpty()) return
        val before = _state.value.sessions
        _state.update { st ->
            st.copy(sessions = st.sessions.map { if (it.id == id) it.copy(session_name = name) else it })
        }
        viewModelScope.launch {
            runCatching { repo.renameSession(id, name) }
                .onFailure { e ->
                    _state.update {
                        it.copy(sessions = before, message = e.message ?: "Не удалось переименовать чат")
                    }
                }
        }
    }

    fun delete(id: Long) {
        val before = _state.value.sessions
        _state.update { st -> st.copy(sessions = st.sessions.filterNot { it.id == id }) }
        viewModelScope.launch {
            runCatching { repo.deleteSessions(listOf(id)) }
                .onFailure { e ->
                    _state.update {
                        it.copy(sessions = before, message = e.message ?: "Не удалось удалить чат")
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    companion object {
        const val PAGE_SIZE = 30
    }
}

private fun chatsCountText(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    val word = when {
        mod100 in 11..14 -> "диалогов"
        mod10 == 1 -> "диалог"
        mod10 in 2..4 -> "диалога"
        else -> "диалогов"
    }
    return "$n $word"
}

@Composable
fun ChatsScreen(onOpenChat: (SessionListItem) -> Unit, onExplore: () -> Unit) {
    val vm: ChatsViewModel = rememberContainerVm(key = "chats") { ChatsViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var renameTarget by remember { mutableStateOf<SessionListItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SessionListItem?>(null) }

    LaunchedEffect(Unit) {
        vm.onEnter()
    }

    LaunchedEffect(listState, state.sessions.size, state.endReached, state.loading) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
            .distinctUntilChanged()
            .collect { nearEnd -> if (nearEnd) vm.loadMore() }
    }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { vm.refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading && state.sessions.isEmpty() -> LoadingBox(Modifier.fillMaxSize())

                state.error != null && state.sessions.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MessageState(
                        icon = Icons.Rounded.CloudOff,
                        title = "Не удалось загрузить чаты",
                        subtitle = state.error,
                        actionText = "Повторить",
                        onAction = { vm.retry() },
                        primaryAction = true,
                    )
                }

                state.sessions.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MessageState(
                        icon = Icons.Rounded.Forum,
                        title = "Пока нет чатов",
                        subtitle = "Выберите персонажа на главной или в поиске — и начните общение.",
                        actionText = "Выбрать персонажа",
                        onAction = onExplore,
                        primaryAction = true,
                    )
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "header") {
                        Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                            Text(
                                text = "Чаты",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = chatsCountText(state.sessions.size) +
                                    if (!state.endReached) " · листайте вниз, чтобы загрузить ещё" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(state.sessions, key = { it.id }) { item ->
                        ChatRow(
                            item = item,
                            onClick = { onOpenChat(item) },
                            onRename = { renameTarget = item },
                            onDelete = { deleteTarget = item },
                        )
                    }
                    item(key = "footer") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                state.loadingMore -> LoadingIndicator(modifier = Modifier.size(28.dp))
                                !state.endReached -> TextButton(onClick = { vm.loadMore() }) { Text("Загрузить ещё") }
                                else -> Text(
                                    text = "Это все ваши чаты",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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

    renameTarget?.let { target ->
        RenameDialog(
            target = target,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                vm.rename(target.id, name)
                renameTarget = null
            },
        )
    }
    deleteTarget?.let { target ->
        DeleteDialog(
            target = target,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.delete(target.id)
                deleteTarget = null
            },
        )
    }
}

@Composable
private fun ChatRow(
    item: SessionListItem,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val robot = item.chat_robot?.robot_info
    val last = item.chat_record.lastOrNull()
    val preview = when {
        last == null -> robot?.scene?.takeIf { it.isNotBlank() }?.let { plainPreview(it) } ?: "Начните диалог"
        else -> (if (last.isFromUser) "Вы: " else "") + plainPreview(last.content)
    }
    val colors = MaterialTheme.colorScheme

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BadgedBox(
                badge = {
                    if (item.unread_count > 0) {
                        Badge {
                            Text(if (item.unread_count > 99) "99+" else item.unread_count.toString())
                        }
                    }
                },
            ) {
                Avatar(url = robot?.avatar, size = 60.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.pinned > 0) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Закреплён",
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = item.displayName.ifBlank { robot?.robot_name ?: "Чат" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatShortDateTime(item.last_time),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.unread_count > 0) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.unread_count > 0) colors.onSurface else colors.onSurfaceVariant,
                    fontWeight = if (item.unread_count > 0) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Действия с чатом")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Переименовать") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить", color = colors.error) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(target: SessionListItem, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember(target.id) { mutableStateOf(target.displayName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        title = { Text("Переименовать чат") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", " ").take(60) },
                    singleLine = true,
                    label = { Text("Название чата") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Новое название будет видно только вам.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun DeleteDialog(target: SessionListItem, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Удалить чат?") },
        text = {
            Text(
                "Диалог «${target.displayName}» и вся его история будут удалены без возможности восстановления.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Удалить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
