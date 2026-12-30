package com.m3waifu.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.ui.components.FeaturedRobotCard
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.RobotCardItem
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val featured: List<RobotCard> = emptyList(),
    val categoryNames: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val discover: List<RobotCard> = emptyList(),
    val categoryResults: List<RobotCard> = emptyList(),
    val categoryLoading: Boolean = false,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val inlineError: String? = null,
)

class HomeViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    private var discoverPage = 1
    private var contentLang: String? = null

    /**
     * Called from the UI once the server has confirmed the language + translation settings.
     * The first call starts loading (the feed is requested only when server translation is
     * ready), subsequent language changes reload the feed in the new language.
     */
    fun onContentLanguage(lang: String) {
        if (lang.isBlank() || lang == contentLang) return
        val first = contentLang == null
        contentLang = lang
        if (first) loadInitial() else refresh()
    }

    fun loadInitial() {
        if (_state.value.loading && _state.value.featured.isNotEmpty()) return
        _state.update { it.copy(loading = true, error = null, inlineError = null) }
        viewModelScope.launch {
            runCatching {
                coroutineScope {
                    val cats = async { repo.homeCategories() }
                    val disc = async { repo.discover(page = 1, limit = 30) }
                    cats.await() to disc.await()
                }
            }.onSuccess { (cats, disc) ->
                val names = cats.asSequence()
                    .flatMap { it.categoryNames.asSequence() }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(14)
                    .toList()
                discoverPage = 1
                _state.update {
                    it.copy(
                        loading = false,
                        error = null,
                        featured = cats.take(10),
                        categoryNames = names,
                        discover = disc,
                        endReached = disc.isEmpty(),
                        selectedCategory = null,
                        categoryResults = emptyList(),
                        categoryLoading = false,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось загрузить ленту",
                    )
                }
            }
        }
    }

    fun refresh() {
        val s = _state.value
        if (s.refreshing) return
        _state.update { it.copy(refreshing = true, inlineError = null) }
        viewModelScope.launch {
            val selected = s.selectedCategory
            runCatching {
                coroutineScope {
                    val cats = async { repo.homeCategories() }
                    val disc = async { repo.discover(page = 1, limit = 30) }
                    val catResults = selected?.let { name -> async { repo.search(name, page = 1, limit = 30).data } }
                    Triple(cats.await(), disc.await(), catResults?.await())
                }
            }.onSuccess { (cats, disc, catResults) ->
                val names = cats.asSequence()
                    .flatMap { it.categoryNames.asSequence() }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(14)
                    .toList()
                discoverPage = 1
                _state.update {
                    it.copy(
                        refreshing = false,
                        loading = false,
                        error = null,
                        featured = cats.take(10),
                        categoryNames = names,
                        discover = disc,
                        endReached = disc.isEmpty(),
                        categoryResults = catResults ?: it.categoryResults,
                        categoryLoading = false,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        refreshing = false,
                        loading = false,
                        inlineError = e.message ?: "Не удалось обновить ленту",
                        error = if (it.discover.isEmpty() && it.featured.isEmpty()) (e.message ?: "Не удалось загрузить ленту") else it.error,
                    )
                }
            }
        }
    }

    fun selectCategory(name: String?) {
        val current = _state.value
        if (current.selectedCategory == name) return
        if (name == null) {
            _state.update { it.copy(selectedCategory = null, categoryLoading = false, inlineError = null) }
            return
        }
        _state.update {
            it.copy(
                selectedCategory = name,
                categoryLoading = true,
                categoryResults = emptyList(),
                inlineError = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.search(name, page = 1, limit = 30) }
                .onSuccess { res ->
                    _state.update {
                        if (it.selectedCategory != name) it
                        else it.copy(categoryLoading = false, categoryResults = res.data, inlineError = null)
                    }
                }
                .onFailure { e ->
                    _state.update {
                        if (it.selectedCategory != name) it
                        else it.copy(
                            categoryLoading = false,
                            inlineError = e.message ?: "Не удалось загрузить категорию",
                        )
                    }
                }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.selectedCategory != null || s.loading || s.loadingMore || s.endReached || s.refreshing) return
        if (s.discover.isEmpty()) return
        _state.update { it.copy(loadingMore = true, inlineError = null) }
        viewModelScope.launch {
            runCatching { repo.discover(page = discoverPage + 1, limit = 30) }
                .onSuccess { more ->
                    if (more.isEmpty()) {
                        _state.update { it.copy(loadingMore = false, endReached = true) }
                    } else {
                        discoverPage += 1
                        _state.update { st ->
                            val existing = st.discover.map { it.robots_id }.toHashSet()
                            val fresh = more.filter { existing.add(it.robots_id) }
                            st.copy(
                                loadingMore = false,
                                discover = st.discover + fresh,
                                endReached = fresh.isEmpty(),
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(loadingMore = false, inlineError = e.message ?: "Не удалось загрузить ещё")
                    }
                }
        }
    }
}

@Composable
fun HomeScreen(contentLang: String?, onRobotClick: (Long) -> Unit) {
    val vm: HomeViewModel = rememberContainerVm(key = "home") { HomeViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()

    LaunchedEffect(contentLang) {
        if (!contentLang.isNullOrBlank()) vm.onContentLanguage(contentLang)
    }

    LaunchedEffect(gridState) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 5
        }
            .distinctUntilChanged()
            .collect { nearEnd -> if (nearEnd) vm.loadMore() }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = { vm.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.loading && state.discover.isEmpty() -> LoadingBox(Modifier.fillMaxSize())

            state.error != null && state.discover.isEmpty() && state.featured.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                MessageState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Не удалось загрузить ленту",
                    subtitle = state.error,
                    actionText = "Повторить",
                    onAction = { vm.loadInitial() },
                    primaryAction = true,
                )
            }

            else -> {
                val cards = if (state.selectedCategory == null) state.discover else state.categoryResults
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                            Text(
                                text = "M3 Waifu",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Персонажи, истории и живое общение — без рекламы",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (state.featured.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                Spacer(Modifier.height(6.dp))
                                SectionTitle("В тренде", modifier = Modifier.padding(horizontal = 2.dp))
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(state.featured, key = { "f_${it.robots_id}" }) { card ->
                                        FeaturedRobotCard(
                                            card = card,
                                            onClick = { onRobotClick(card.robots_id) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Spacer(Modifier.height(4.dp))
                            SectionTitle(
                                text = if (state.selectedCategory == null) "Для тебя" else "Категория «${state.selectedCategory}»",
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item(key = "chip_all") {
                                    val selected = state.selectedCategory == null
                                    FilterChip(
                                        selected = selected,
                                        onClick = { vm.selectCategory(null) },
                                        label = { Text("Все") },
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
                                items(state.categoryNames, key = { "chip_$it" }) { name ->
                                    val selected = state.selectedCategory == name
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            vm.selectCategory(if (selected) null else name)
                                        },
                                        label = { Text(name) },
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

                    if (state.selectedCategory != null && state.categoryLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                LoadingIndicator()
                            }
                        }
                    } else if (cards.isEmpty() && state.selectedCategory != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (state.inlineError != null) {
                                MessageState(
                                    icon = Icons.Rounded.CloudOff,
                                    title = "Не удалось загрузить категорию",
                                    subtitle = state.inlineError,
                                    actionText = "Повторить",
                                    onAction = {
                                        val name = state.selectedCategory
                                        vm.selectCategory(null)
                                        if (name != null) vm.selectCategory(name)
                                    },
                                )
                            } else {
                                MessageState(
                                    icon = Icons.Rounded.Search,
                                    title = "Здесь пока пусто",
                                    subtitle = "Попробуйте другую категорию или загляните в поиск.",
                                )
                            }
                        }
                    } else {
                        val prefix = if (state.selectedCategory == null) "d" else "c"
                        items(cards, key = { "${prefix}_${it.robots_id}" }) { card ->
                            RobotCardItem(
                                card = card,
                                onClick = { onRobotClick(card.robots_id) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (state.selectedCategory == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val inlineError = state.inlineError
                                when {
                                    state.loadingMore -> LoadingIndicator()
                                    inlineError != null -> Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = inlineError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        TextButton(onClick = { vm.loadMore() }) { Text("Повторить") }
                                    }

                                    state.endReached -> Text(
                                        text = "Вы просмотрели всё — загляните позже ✨",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    else -> TextButton(onClick = { vm.loadMore() }) { Text("Показать ещё") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
