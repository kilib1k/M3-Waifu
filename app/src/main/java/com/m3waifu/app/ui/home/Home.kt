package com.m3waifu.app.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.HomeSection
import com.m3waifu.app.data.HomeSectionContent
import com.m3waifu.app.ui.components.FeaturedRobotCard
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.RobotCardItem
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val inlineError: String? = null,
    val sections: List<HomeSection> = emptyList(),
)

class HomeViewModel(private val repo: HiWaifuRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    private var contentLang: String? = null

    /**
     * Called from the UI once the server has confirmed the language + translation settings.
     * The feed is requested only after server translation is ready; a language switch
     * reloads the server-composed feed in the new language.
     */
    fun onContentLanguage(lang: String) {
        if (lang.isBlank() || lang == contentLang) return
        val first = contentLang == null
        contentLang = lang
        if (first) loadInitial() else refresh()
    }

    fun loadInitial() {
        if (_state.value.loading && _state.value.sections.isNotEmpty()) return
        _state.update { it.copy(loading = true, error = null, inlineError = null) }
        viewModelScope.launch {
            runCatching { repo.appHome() }
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = null,
                            inlineError = null,
                            sections = list,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { st ->
                        st.copy(
                            loading = false,
                            refreshing = false,
                            error = if (st.sections.isEmpty()) {
                                e.message ?: "Не удалось загрузить ленту"
                            } else {
                                st.error
                            },
                            inlineError = if (st.sections.isNotEmpty()) {
                                e.message ?: "Не удалось обновить ленту"
                            } else {
                                null
                            },
                        )
                    }
                }
        }
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true, inlineError = null) }
        viewModelScope.launch {
            runCatching { repo.appHome() }
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            refreshing = false,
                            loading = false,
                            error = null,
                            inlineError = null,
                            sections = list,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { st ->
                        st.copy(
                            refreshing = false,
                            loading = false,
                            error = if (st.sections.isEmpty()) {
                                e.message ?: "Не удалось загрузить ленту"
                            } else {
                                st.error
                            },
                            inlineError = if (st.sections.isNotEmpty()) {
                                e.message ?: "Не удалось обновить ленту"
                            } else {
                                null
                            },
                        )
                    }
                }
        }
    }
}

@Composable
fun HomeScreen(contentLang: String?, onRobotClick: (Long) -> Unit) {
    val vm: HomeViewModel = rememberContainerVm(key = "home") { HomeViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(contentLang) {
        if (!contentLang.isNullOrBlank()) vm.onContentLanguage(contentLang)
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = { vm.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.loading && state.sections.isEmpty() -> LoadingBox(Modifier.fillMaxSize())

            state.error != null && state.sections.isEmpty() -> Box(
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
                val blocks = remember(state.sections) {
                    state.sections.filter { it.resolvedContent != null }
                }
                val inlineError = state.inlineError
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "home_header") { HomeHeader() }
                    if (inlineError != null) {
                        item(key = "home_inline_error") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = inlineError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { vm.refresh() }) { Text("Повторить") }
                            }
                        }
                    }
                    if (blocks.isEmpty()) {
                        item(key = "home_empty") {
                            MessageState(
                                icon = Icons.Rounded.SmartToy,
                                title = "Лента пока пуста",
                                subtitle = "Потяните вниз, чтобы обновить подборки.",
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = blocks,
                            key = { index, section -> "home_section_${section.id}_$index" },
                        ) { _, section ->
                            HomeSectionBlock(section = section, onRobotClick = onRobotClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(
            text = "M3 Waifu",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Для вас — подборки и рекомендации Hi Waifu",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HomeSectionBlock(section: HomeSection, onRobotClick: (Long) -> Unit) {
    val content = section.resolvedContent ?: return
    val type = section.type.lowercase()
    val hasRobots = content.robots.any { it.robots_id > 0L }
    if (type == "featured" || type == "recommend" || type == "best" || type == "ranking") {
        if (hasRobots) HomeRobotSection(content, wideCards = type == "featured", onRobotClick = onRobotClick)
    } else if (type == "banner" || type == "activity" || type == "card" || hasRobots) {
        HomePromoCard(content, onRobotClick = onRobotClick)
    } else if (content.image.isNotBlank() || content.in_top_image.isNotBlank() ||
        content.title.isNotBlank() || content.in_title.isNotBlank()
    ) {
        HomePromoCard(content, onRobotClick = onRobotClick)
    }
}

@Composable
private fun HomeRobotSection(
    content: HomeSectionContent,
    wideCards: Boolean,
    onRobotClick: (Long) -> Unit,
) {
    val title = content.title.ifBlank { content.in_title }.trim()
    Column {
        if (title.isNotBlank()) SectionTitle(text = title)
        if (content.description.isNotBlank()) {
            Text(
                text = content.description.trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(
                items = content.robots,
                key = { index, card -> "home_robot_${content.id}_${card.robots_id}_$index" },
            ) { _, card ->
                if (wideCards) {
                    FeaturedRobotCard(
                        card = card,
                        onClick = { if (card.robots_id > 0L) onRobotClick(card.robots_id) },
                    )
                } else {
                    RobotCardItem(
                        card = card,
                        onClick = { if (card.robots_id > 0L) onRobotClick(card.robots_id) },
                        modifier = Modifier.width(146.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePromoCard(content: HomeSectionContent, onRobotClick: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val image = content.in_top_image.ifBlank { content.image }.trim()
    val title = content.title.ifBlank { content.in_title }.trim()
    val subtitle = content.description.ifBlank { content.in_content }.trim()
    val link = content.link.trim()
    val robotId = content.robots.firstOrNull { it.robots_id > 0L }?.robots_id ?: 0L
    val uriHandler = LocalUriHandler.current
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
        Box(Modifier.fillMaxWidth().aspectRatio(2.05f)) {
            if (image.isNotBlank()) {
                AsyncImage(
                    model = image,
                    contentDescription = title.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            if (image.isNotBlank() && (title.isNotBlank() || subtitle.isNotBlank())) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0.25f to Color.Transparent,
                                1f to Color(0xF20E0A18),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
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
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.84f),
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
