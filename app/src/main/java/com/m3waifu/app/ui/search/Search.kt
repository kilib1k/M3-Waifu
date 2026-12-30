package com.m3waifu.app.ui.search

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.RobotRowItem
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<RobotCard> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val searched: Boolean = false,
    val searchedKeyword: String = "",
    val error: String? = null,
    val isNsfwTip: Boolean = false,
    val endReached: Boolean = false,
    val page: Int = 1,
)

class SearchViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    private var searchJob: Job? = null
    private var moreJob: Job? = null
    private var requestSeq = 0

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        if (value.isBlank()) {
            requestSeq++
            _state.update {
                it.copy(
                    results = emptyList(),
                    loading = false,
                    loadingMore = false,
                    searched = false,
                    searchedKeyword = "",
                    error = null,
                    isNsfwTip = false,
                    endReached = false,
                    page = 1,
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            runSearch(value.trim())
        }
    }

    fun searchNow() {
        val q = _state.value.query.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        viewModelScope.launch { runSearch(q) }
    }

    fun clear() {
        searchJob?.cancel()
        requestSeq++
        _state.value = SearchUiState()
    }

    private suspend fun runSearch(keyword: String) {
        if (keyword.isEmpty()) return
        val seq = ++requestSeq
        moreJob?.cancel()
        _state.update {
            it.copy(
                loading = true,
                loadingMore = false,
                error = null,
                searched = true,
                searchedKeyword = keyword,
                results = emptyList(),
                endReached = false,
                page = 1,
                isNsfwTip = false,
            )
        }
        runCatching { repo.search(keyword, page = 1, limit = 30) }
            .onSuccess { res ->
                if (seq != requestSeq) return@onSuccess
                _state.update {
                    it.copy(
                        loading = false,
                        results = res.data,
                        isNsfwTip = res.is_nsfw_tip,
                        endReached = res.data.isEmpty(),
                        page = 1,
                        error = null,
                    )
                }
            }
            .onFailure { e ->
                if (seq != requestSeq) return@onFailure
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось выполнить поиск",
                    )
                }
            }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.endReached || !s.searched || s.searchedKeyword.isBlank()) return
        if (moreJob?.isActive == true) return
        val nextPage = s.page + 1
        val seq = requestSeq
        _state.update { it.copy(loadingMore = true) }
        moreJob = viewModelScope.launch {
            runCatching { repo.search(s.searchedKeyword, page = nextPage, limit = 30) }
                .onSuccess { res ->
                    if (seq != requestSeq) return@onSuccess
                    _state.update { st ->
                        val existing = st.results.map { it.robots_id }.toHashSet()
                        val fresh = res.data.filter { existing.add(it.robots_id) }
                        st.copy(
                            loadingMore = false,
                            results = st.results + fresh,
                            page = nextPage,
                            endReached = fresh.isEmpty(),
                        )
                    }
                }
                .onFailure { e ->
                    if (seq != requestSeq) return@onFailure
                    _state.update { it.copy(loadingMore = false, error = null) }
                }
        }
    }

    fun consumeError() {
        _state.update { it.copy(error = null) }
    }
}

@Composable
fun SearchScreen(onRobotClick: (Long) -> Unit) {
    val vm: SearchViewModel = rememberContainerVm(key = "search") { SearchViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
            .distinctUntilChanged()
            .collect { nearEnd -> if (nearEnd) vm.loadMore() }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Поиск",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Имя, сюжет или категория…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { vm.clear() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focus.clearFocus()
                        vm.searchNow()
                    },
                ),
            )
            Spacer(Modifier.height(4.dp))
        }

        when {
            state.loading -> LoadingBox(Modifier.fillMaxSize())

            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Ошибка поиска",
                    subtitle = state.error,
                    actionText = "Повторить",
                    onAction = { vm.searchNow() },
                    primaryAction = true,
                )
            }

            !state.searched -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(
                    icon = Icons.Rounded.Search,
                    title = "Найдите своего персонажа",
                    subtitle = "Введите имя, сюжет или категорию — например, «CEO», «Anime» или «Romance».",
                )
            }

            state.results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(
                    icon = Icons.Rounded.SearchOff,
                    title = "Ничего не найдено",
                    subtitle = "По запросу «${state.searchedKeyword}» ничего нет. Попробуйте изменить формулировку.",
                )
            }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.isNsfwTip) {
                    item(key = "nsfw_tip") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Часть результатов скрыта. Включите 18+ в профиле, чтобы видеть больше.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
                item(key = "count") {
                    Text(
                        text = "Результаты по запросу «${state.searchedKeyword}»",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.results, key = { it.robots_id }) { card ->
                    RobotRowItem(card = card, onClick = { onRobotClick(card.robots_id) })
                }
                item(key = "footer") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            state.loadingMore -> LoadingIndicator()
                            state.endReached -> Text(
                                text = "Больше результатов нет",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            else -> TextButton(onClick = { vm.loadMore() }) { Text("Загрузить ещё") }
                        }
                    }
                }
            }
        }
    }
}
