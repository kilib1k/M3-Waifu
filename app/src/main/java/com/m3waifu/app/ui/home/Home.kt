package com.m3waifu.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as gridItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.HomeCategory
import com.m3waifu.app.data.HomeSection
import com.m3waifu.app.data.HomeSectionContent
import com.m3waifu.app.data.RobotCard
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.components.plainPreview
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

// ---------------------------------------------------------------- tabs / state

sealed class HomeTab {
    object Favs : HomeTab()
    object ForYou : HomeTab()
    object Explore : HomeTab()
    data class Category(val id: Int, val name: String) : HomeTab()

    val key: String
        get() = when (this) {
            Favs -> "favs"
            ForYou -> "foryou"
            Explore -> "explore"
            is Category -> "cat_$id"
        }
}

data class FeedState(
    val items: List<RobotCard> = emptyList(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val endReached: Boolean = false,
    val page: Int = 0,
    val error: String? = null,
    val inlineError: String? = null,
)

data class ExploreState(
    val sections: List<HomeSection> = emptyList(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
)

data class HomeUiState(
    val categories: List<HomeCategory> = emptyList(),
    val categoriesLoaded: Boolean = false,
    val selectedTab: HomeTab = HomeTab.ForYou,
    val forYou: FeedState = FeedState(),
    val categoryFeeds: Map<Int, FeedState> = emptyMap(),
    val favorites: FeedState = FeedState(),
    val explore: ExploreState = ExploreState(),
) {
    val currentFeed: FeedState
        get() = when (val tab = selectedTab) {
            HomeTab.ForYou -> forYou
            HomeTab.Favs -> favorites
            is HomeTab.Category -> categoryFeeds[tab.id] ?: FeedState()
            HomeTab.Explore -> FeedState()
        }
}

private data class FeedPage(
    val items: List<RobotCard>,
    val endReached: Boolean,
)

private const val FEED_PAGE_SIZE = 30

class HomeViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    private var contentLang: String? = null

    /**
     * Called from the UI once the server has confirmed the language + translation settings.
     * The feed is requested only after server translation is ready; a language switch
     * reloads all loaded tabs in the new language.
     */
    fun onContentLanguage(lang: String) {
        if (lang.isBlank() || lang == contentLang) return
        val first = contentLang == null
        contentLang = lang
        if (first) {
            loadInitial()
        } else {
            _state.update {
                it.copy(
                    categories = emptyList(),
                    categoriesLoaded = false,
                    forYou = FeedState(),
                    categoryFeeds = emptyMap(),
                    favorites = FeedState(),
                    explore = ExploreState(),
                    selectedTab = if (it.selectedTab is HomeTab.Category) HomeTab.ForYou else it.selectedTab,
                )
            }
            loadInitial()
        }
    }

    fun loadInitial() {
        loadCategories()
        loadFeedInitial(HomeTab.ForYou)
        val selected = _state.value.selectedTab
        if (selected != HomeTab.ForYou) ensureTabLoaded(selected)
    }

    private fun loadCategories() {
        if (_state.value.categoriesLoaded) return
        viewModelScope.launch {
            runCatching { repo.homeCategoryTabs() }
                .onSuccess { list ->
                    _state.update { it.copy(categories = list, categoriesLoaded = true) }
                }
                .onFailure {
                    _state.update { it.copy(categoriesLoaded = true) }
                }
        }
    }

    fun selectTab(tab: HomeTab) {
        if (_state.value.selectedTab.key == tab.key) return
        _state.update { it.copy(selectedTab = tab) }
        ensureTabLoaded(tab)
    }

    private fun ensureTabLoaded(tab: HomeTab) {
        when (tab) {
            HomeTab.Explore -> {
                val ex = _state.value.explore
                if (!ex.loaded && !ex.loading) loadExplore(refresh = false)
            }

            HomeTab.Favs -> {
                val feed = _state.value.favorites
                if (!feed.loaded && !feed.loading) loadFeedInitial(HomeTab.Favs)
            }

            HomeTab.ForYou -> {
                val feed = _state.value.forYou
                if (!feed.loaded && !feed.loading) loadFeedInitial(HomeTab.ForYou)
            }

            is HomeTab.Category -> {
                val feed = _state.value.categoryFeeds[tab.id]
                if (feed == null || (!feed.loaded && !feed.loading)) loadFeedInitial(tab)
            }
        }
    }

    fun refresh() {
        val tab = _state.value.selectedTab
        if (tab == HomeTab.Explore) {
            loadExplore(refresh = true)
            return
        }
        val feed = _state.value.currentFeed
        if (feed.refreshing || feed.loading) return
        updateFeed(tab) { it.copy(refreshing = true, inlineError = null) }
        viewModelScope.launch {
            runCatching { fetchFeedPage(tab, 1) }
                .onSuccess { res ->
                    updateFeed(tab) { st ->
                        st.copy(
                            items = dedupe(res.items),
                            page = 1,
                            loaded = true,
                            loading = false,
                            loadingMore = false,
                            refreshing = false,
                            endReached = res.endReached,
                            error = null,
                            inlineError = null,
                        )
                    }
                }
                .onFailure { e ->
                    val msg = e.message ?: "Не удалось обновить ленту"
                    updateFeed(tab) { st ->
                        st.copy(
                            loading = false,
                            refreshing = false,
                            error = if (st.items.isEmpty()) msg else st.error,
                            inlineError = if (st.items.isNotEmpty()) msg else null,
                        )
                    }
                }
        }
        if (!_state.value.categoriesLoaded) loadCategories()
    }

    private fun loadFeedInitial(tab: HomeTab) {
        if (tab == HomeTab.Explore) return
        updateFeed(tab) { st ->
            if (st.loading || st.refreshing) st
            else st.copy(
                loading = st.items.isEmpty(),
                loadingMore = false,
                error = null,
                inlineError = null,
            )
        }
        viewModelScope.launch {
            runCatching { fetchFeedPage(tab, 1) }
                .onSuccess { res ->
                    updateFeed(tab) { st ->
                        st.copy(
                            items = dedupe(res.items),
                            page = 1,
                            loaded = true,
                            loading = false,
                            loadingMore = false,
                            refreshing = false,
                            endReached = res.endReached,
                            error = null,
                            inlineError = null,
                        )
                    }
                }
                .onFailure { e ->
                    val msg = e.message ?: "Не удалось загрузить ленту"
                    updateFeed(tab) { st ->
                        st.copy(
                            loading = false,
                            refreshing = false,
                            loaded = st.items.isNotEmpty(),
                            error = if (st.items.isEmpty()) msg else st.error,
                            inlineError = if (st.items.isNotEmpty()) msg else null,
                        )
                    }
                }
        }
    }

    fun retryFeed(tab: HomeTab) {
        if (tab == HomeTab.Explore) loadExplore(refresh = false)
        else loadFeedInitial(tab)
    }

    fun loadMore() {
        val snapshot = _state.value
        val tab = snapshot.selectedTab
        if (tab == HomeTab.Explore) return
        val feed = snapshot.currentFeed
        if (!feed.loaded || feed.loading || feed.loadingMore || feed.refreshing || feed.endReached) return
        if (feed.items.isEmpty()) return
        updateFeed(tab) { it.copy(loadingMore = true, inlineError = null) }
        val nextPage = feed.page + 1
        viewModelScope.launch {
            runCatching { fetchFeedPage(tab, nextPage) }
                .onSuccess { res ->
                    updateFeed(tab) { st ->
                        if (st.page >= nextPage) {
                            st.copy(loadingMore = false)
                        } else {
                            val existing = st.items.mapTo(HashSet()) { it.robots_id }
                            val fresh = res.items.filter { it.robots_id > 0L && existing.add(it.robots_id) }
                            st.copy(
                                items = st.items + fresh,
                                page = nextPage,
                                loadingMore = false,
                                endReached = res.endReached || res.items.isEmpty(),
                                inlineError = null,
                            )
                        }
                    }
                }
                .onFailure { e ->
                    updateFeed(tab) { st ->
                        st.copy(
                            loadingMore = false,
                            inlineError = e.message ?: "Не удалось загрузить ещё",
                        )
                    }
                }
        }
    }

    fun loadExplore(refresh: Boolean) {
        val cur = _state.value.explore
        if (refresh) {
            if (cur.refreshing) return
            _state.update { it.copy(explore = cur.copy(refreshing = true, error = null)) }
        } else {
            if (cur.loading || cur.loaded) return
            _state.update { it.copy(explore = cur.copy(loading = true, error = null)) }
        }
        viewModelScope.launch {
            runCatching { repo.appHome() }
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            explore = ExploreState(
                                sections = list,
                                loaded = true,
                                loading = false,
                                refreshing = false,
                                error = null,
                            ),
                        )
                    }
                }
                .onFailure { e ->
                    val msg = e.message ?: "Не удалось загрузить подборки"
                    _state.update { s ->
                        s.copy(
                            explore = s.explore.copy(
                                loading = false,
                                refreshing = false,
                                loaded = s.explore.sections.isNotEmpty(),
                                error = if (s.explore.sections.isEmpty()) msg else null,
                            ),
                        )
                    }
                }
        }
    }

    private suspend fun fetchFeedPage(tab: HomeTab, page: Int): FeedPage = when (tab) {
        HomeTab.Favs -> {
            val result = repo.favoriteRobots(page, FEED_PAGE_SIZE)
            FeedPage(result.items, !result.hasMore)
        }

        HomeTab.ForYou -> {
            val items = repo.recommendRobots(page, FEED_PAGE_SIZE, categoryId = null)
            FeedPage(items, items.isEmpty())
        }

        is HomeTab.Category -> {
            val items = repo.recommendRobots(page, FEED_PAGE_SIZE, categoryId = tab.id)
            FeedPage(items, items.isEmpty())
        }

        HomeTab.Explore -> FeedPage(emptyList(), true)
    }

    private fun dedupe(items: List<RobotCard>): List<RobotCard> {
        val seen = HashSet<Long>()
        return items.filter { it.robots_id > 0L && seen.add(it.robots_id) }
    }

    private fun updateFeed(tab: HomeTab, transform: (FeedState) -> FeedState) {
        _state.update { s ->
            when (tab) {
                HomeTab.ForYou -> s.copy(forYou = transform(s.forYou))
                HomeTab.Favs -> s.copy(favorites = transform(s.favorites))
                is HomeTab.Category -> s.copy(
                    categoryFeeds = s.categoryFeeds + (tab.id to transform(s.categoryFeeds[tab.id] ?: FeedState())),
                )

                HomeTab.Explore -> s
            }
        }
    }
}

// ---------------------------------------------------------------- screen

@Composable
fun HomeScreen(contentLang: String?, onRobotClick: (Long) -> Unit) {
    val vm: HomeViewModel = rememberContainerVm(key = "home") { HomeViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(contentLang) {
        if (!contentLang.isNullOrBlank()) vm.onContentLanguage(contentLang)
    }

    Column(Modifier.fillMaxSize()) {
        HomeTabsRow(state = state, onSelect = vm::selectTab)
        Box(Modifier.fillMaxSize()) {
            val tab = state.selectedTab
            if (tab == HomeTab.Explore) {
                ExploreTabContent(
                    state = state.explore,
                    onRobotClick = onRobotClick,
                    onRefresh = { vm.loadExplore(refresh = true) },
                    onRetry = { vm.retryFeed(HomeTab.Explore) },
                )
            } else {
                val feed = state.currentFeed
                key(tab.key) {
                    FeedTabContent(
                        tab = tab,
                        feed = feed,
                        onRobotClick = onRobotClick,
                        onRefresh = { vm.refresh() },
                        onRetry = { vm.retryFeed(tab) },
                        onLoadMore = { vm.loadMore() },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTabsRow(state: HomeUiState, onSelect: (HomeTab) -> Unit) {
    val tabs = remember(state.categories) {
        buildList {
            add(HomeTab.Favs)
            add(HomeTab.ForYou)
            add(HomeTab.Explore)
            state.categories.forEach { add(HomeTab.Category(it.cid, it.name)) }
        }
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rowItems(tabs, key = { it.key }) { tab ->
            val selected = state.selectedTab.key == tab.key
            val label = when (tab) {
                HomeTab.Favs -> "Favs"
                HomeTab.ForYou -> "Для вас"
                HomeTab.Explore -> "Исследовать"
                is HomeTab.Category -> tab.name
            }
            HomeTabChip(label = label, selected = selected, onClick = { onSelect(tab) })
        }
    }
}

@Composable
private fun HomeTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.onSurface else colors.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.surface else colors.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- feed

@Composable
private fun FeedTabContent(
    tab: HomeTab,
    feed: FeedState,
    onRobotClick: (Long) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val gridState = rememberLazyStaggeredGridState()

    LaunchedEffect(gridState, feed.loaded) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
            total > 0 && last >= total - 6
        }
            .distinctUntilChanged()
            .collect { nearEnd -> if (nearEnd) onLoadMore() }
    }

    PullToRefreshBox(
        isRefreshing = feed.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            feed.items.isEmpty() && feed.error != null -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                MessageState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Не удалось загрузить ленту",
                    subtitle = feed.error,
                    actionText = "Повторить",
                    onAction = onRetry,
                    primaryAction = true,
                )
            }

            feed.items.isEmpty() && (feed.loading || !feed.loaded) -> LoadingBox(Modifier.fillMaxSize())

            feed.items.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (tab == HomeTab.Favs) {
                    MessageState(
                        icon = Icons.Rounded.Inbox,
                        title = "Здесь пока ничего нет",
                        subtitle = "Персонажи, которых вы добавили в избранное, появятся здесь.",
                    )
                } else {
                    MessageState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Лента пока пуста",
                        subtitle = "Потяните вниз, чтобы обновить подборку.",
                        actionText = "Обновить",
                        onAction = onRefresh,
                    )
                }
            }

            else -> LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(minSize = 156.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalItemSpacing = 8.dp,
            ) {
                gridItems(
                    items = feed.items,
                    key = { it.robots_id },
                ) { card ->
                    MasonryRobotCard(card = card, onClick = { onRobotClick(card.robots_id) })
                }
                item(
                    key = "feed_footer_${tab.key}",
                    span = StaggeredGridItemSpan.FullLine,
                ) {
                    FeedFooter(
                        feed = feed,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedFooter(feed: FeedState, onLoadMore: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        val inlineError = feed.inlineError
        when {
            feed.loadingMore -> LoadingIndicator()

            inlineError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = inlineError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onLoadMore) { Text("Повторить") }
            }

            feed.endReached -> Text(
                text = "Вы просмотрели всё — загляните позже",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> TextButton(onClick = onLoadMore) { Text("Показать ещё") }
        }
    }
}

@Composable
private fun MasonryRobotCard(card: RobotCard, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fallbackRatio = remember(card.robots_id) {
        val ratios = floatArrayOf(0.78f, 0.88f, 1.0f)
        val hash = (card.robots_id xor (card.robots_id ushr 32)).toInt() and 0x7fffffff
        ratios[hash % ratios.size]
    }
    var imageRatio by remember(card.robots_id, card.avatar) { mutableStateOf(fallbackRatio) }
    val sceneText = remember(card.scene, card.robot_description) {
        plainPreview(card.scene.ifBlank { card.robot_description })
    }
    val author = card.authorName.trim()

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (card.avatar.isNotBlank()) {
                AsyncImage(
                    model = card.avatar,
                    contentDescription = card.robot_name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(imageRatio),
                    onSuccess = { success ->
                        val image = success.result.image
                        if (image.width > 0 && image.height > 0) {
                            imageRatio = (image.width.toFloat() / image.height.toFloat())
                                .coerceIn(0.62f, 1.25f)
                        }
                    },
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(imageRatio)
                        .background(colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.30f to Color.Transparent,
                            0.68f to Color(0x990B0816),
                            1f to Color(0xF20B0816),
                        ),
                    ),
            )

            if (card.upvote_count > 0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xB8131018))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = null,
                        tint = Color(0xFFFFC857),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = compactCount(card.upvote_count.toLong()),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 11.dp),
            ) {
                Text(
                    text = card.robot_name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sceneText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sceneText,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (author.isNotBlank()) {
                        Text(
                            text = "@$author",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = compactCount(card.chat_num),
                        color = Color.White.copy(alpha = 0.86f),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun compactCount(value: Long): String = when {
    value >= 1_000_000L -> String.format(Locale.US, "%.1fm", value / 1_000_000.0)
    value >= 1_000L -> String.format(Locale.US, "%.1fk", value / 1000.0)
    else -> value.toString()
}

// ---------------------------------------------------------------- explore ("Исследовать")

@Composable
private fun ExploreTabContent(
    state: ExploreState,
    onRobotClick: (Long) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.sections.isEmpty() && state.loading -> LoadingBox(Modifier.fillMaxSize())

            state.sections.isEmpty() && state.error != null -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                MessageState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Не удалось загрузить подборки",
                    subtitle = state.error,
                    actionText = "Повторить",
                    onAction = onRetry,
                    primaryAction = true,
                )
            }

            else -> {
                val blocks = remember(state.sections) {
                    state.sections.filter { it.resolvedContent != null }
                }
                if (blocks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        MessageState(
                            icon = Icons.Rounded.SmartToy,
                            title = "Подборок пока нет",
                            subtitle = "Потяните вниз, чтобы обновить.",
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        itemsIndexed(
                            items = blocks,
                            key = { index, section -> "explore_${section.id}_$index" },
                        ) { _, section ->
                            ExploreSectionBlock(section = section, onRobotClick = onRobotClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreSectionBlock(section: HomeSection, onRobotClick: (Long) -> Unit) {
    val content = section.resolvedContent ?: return
    val type = section.type.lowercase()
    val robots = content.robots.filter { it.robots_id > 0L }
    val title = section.displayTitle.trim()
    when {
        type == "banner" -> ExploreBanner(content = content)
        type == "activity" || type == "card" -> ExplorePromo(content = content, badge = type == "activity", onRobotClick = onRobotClick)
        robots.isNotEmpty() -> ExploreRobotRow(title = title, robots = robots, onRobotClick = onRobotClick)
        content.image.isNotBlank() || content.in_top_image.isNotBlank() ->
            ExplorePromo(content = content, badge = false, onRobotClick = onRobotClick)
    }
}

@Composable
private fun ExploreBanner(content: HomeSectionContent) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val image = content.image.ifBlank { content.in_top_image }.trim()
    val link = content.link.trim()
    val isTutorial = link.contains("creating-chatbots", ignoreCase = true)
    val title = content.title.ifBlank { if (isTutorial) "Robot Creation Tutorial" else "" }.trim()
    val subtitle = content.description.ifBlank { if (isTutorial) "Teach you how to create a useful robot." else "" }.trim()
    val clickable = link.isNotBlank()
    Card(
        onClick = { if (link.isNotBlank()) runCatching { uriHandler.openUri(link) } },
        enabled = clickable,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(3.1f)) {
            if (image.isNotBlank()) {
                AsyncImage(
                    model = image,
                    contentDescription = title.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(colors.secondaryContainer))
            }
            if (title.isNotBlank() || subtitle.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color(0xD90B0816),
                                0.62f to Color(0x660B0816),
                                1f to Color.Transparent,
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.72f)
                        .padding(horizontal = 16.dp),
                ) {
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorePromo(
    content: HomeSectionContent,
    badge: Boolean,
    onRobotClick: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val image = content.in_top_image.ifBlank { content.image }.trim()
    val link = content.link.trim()
    val title = content.title.ifBlank { content.in_title }.ifBlank { content.in_content }.trim()
    val rawSubtitle = content.description.ifBlank { content.in_content }.trim()
    val subtitle = if (rawSubtitle == title) content.in_title.trim() else rawSubtitle
    val robotId = content.robots.firstOrNull { it.robots_id > 0L }?.robots_id ?: 0L
    val clickable = robotId > 0L || link.isNotBlank()
    Card(
        onClick = {
            if (robotId > 0L) {
                onRobotClick(robotId)
            } else if (link.isNotBlank()) {
                runCatching { uriHandler.openUri(link) }
            }
        },
        enabled = clickable,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(2.25f)) {
            if (image.isNotBlank()) {
                AsyncImage(
                    model = image,
                    contentDescription = title.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(colors.secondaryContainer))
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color(0xE60B0816),
                            0.66f to Color(0x880B0816),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            if (badge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE94B7B))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "Выбор редакции",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.74f)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreRobotRow(
    title: String,
    robots: List<RobotCard>,
    onRobotClick: (Long) -> Unit,
) {
    Column {
        if (title.isNotBlank()) SectionTitle(text = title)
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rowItems(robots, key = { it.robots_id }) { card ->
                ExploreRobotTile(card = card, onClick = { onRobotClick(card.robots_id) })
            }
        }
    }
}

@Composable
private fun ExploreRobotTile(card: RobotCard, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.width(136.dp).aspectRatio(0.92f),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (card.avatar.isNotBlank()) {
                AsyncImage(
                    model = card.avatar,
                    contentDescription = card.robot_name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.35f to Color.Transparent,
                            1f to Color(0xD90B0816),
                        ),
                    ),
            )
            Text(
                text = card.robot_name,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
    }
}
