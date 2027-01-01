package com.m3waifu.app.ui.robot

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.m3waifu.app.data.HiWaifuRepository
import com.m3waifu.app.data.LorebookDetail
import com.m3waifu.app.data.LorebookItem
import com.m3waifu.app.data.OtherLangVersion
import com.m3waifu.app.data.RobotComment
import com.m3waifu.app.data.RobotDetail
import com.m3waifu.app.data.asString
import com.m3waifu.app.ui.components.Avatar
import com.m3waifu.app.ui.components.LoadingBox
import com.m3waifu.app.ui.components.MarkupText
import com.m3waifu.app.ui.components.MessageState
import com.m3waifu.app.ui.components.formatCount
import com.m3waifu.app.ui.components.formatShortDateTime
import com.m3waifu.app.ui.components.plainPreview
import com.m3waifu.app.ui.languageLabel
import com.m3waifu.app.ui.rememberContainerVm
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class RobotDetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val detail: RobotDetail? = null,
    val openingChat: Boolean = false,
    val chatError: String? = null,
    val togglingCollect: Boolean = false,
    val togglingUpvote: Boolean = false,
    val message: String? = null,
    /** Loaded lorebook contents keyed by lorebook id (loaded on demand). */
    val lorebookDetails: Map<Long, LorebookDetail> = emptyMap(),
    val lorebookLoading: Set<Long> = emptySet(),
    val lorebookErrors: Map<Long, String> = emptyMap(),
    val deleting: Boolean = false,
    val deleteError: String? = null,
    // ---- comments (bottom sheet, loaded on demand)
    val commentsOpen: Boolean = false,
    /** 1 = popular first, 2 = newest first. */
    val commentsOrder: Int = 1,
    val comments: List<RobotComment> = emptyList(),
    val commentsLoading: Boolean = false,
    val commentsLoadingMore: Boolean = false,
    val commentsLoaded: Boolean = false,
    val commentsHasMore: Boolean = true,
    val commentsPage: Int = 0,
    val commentsError: String? = null,
    val expandedReplies: Set<Long> = emptySet(),
    val replies: Map<Long, List<RobotComment>> = emptyMap(),
    val repliesLoading: Set<Long> = emptySet(),
    val repliesLoadingMore: Set<Long> = emptySet(),
    val repliesHasMore: Map<Long, Boolean> = emptyMap(),
    val repliesPage: Map<Long, Int> = emptyMap(),
    val repliesErrors: Map<Long, String> = emptyMap(),
    // ---- writing comments
    val commentReplyTarget: CommentReplyTarget? = null,
    val commentSending: Boolean = false,
    val commentSendError: String? = null,
    /** Incremented after every successful send so the composer can clear its text field. */
    val commentSentTick: Int = 0,
    // ---- deleting own comments
    val commentDeleting: Set<Long> = emptySet(),
    val commentDeleteError: String? = null,
    // ---- liking comments and replies (toggles on/off)
    val commentLiking: Set<Long> = emptySet(),
    val commentLikeError: String? = null,
    // ---- on-demand translation of comments and replies
    val commentTranslating: Set<Long> = emptySet(),
    val commentTranslateError: String? = null,
)

/** The comment/reply the user is currently answering in the composer. */
data class CommentReplyTarget(
    /** Top-level comment under which the new reply will be shown. */
    val rootCommentId: Long,
    /** Comment id sent to the server as `comment_id` (parent comment or a reply). */
    val targetCommentId: Long,
    /** Author of the target reply; only needed when replying to another reply. */
    val targetUserId: Long = 0L,
    val targetAuthor: String = "",
)

sealed interface RobotDetailEvent {
    data class OpenChat(val sessionId: Long, val chatId: String) : RobotDetailEvent
    data object Deleted : RobotDetailEvent
}

class RobotDetailViewModel(
    private val repo: HiWaifuRepository,
    private val robotId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(RobotDetailUiState())
    val state: StateFlow<RobotDetailUiState> = _state

    private val _events = MutableSharedFlow<RobotDetailEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<RobotDetailEvent> = _events

    /** Loads (or silently refreshes) the robot details. */
    fun reload() {
        val hasData = _state.value.detail != null
        _state.update { it.copy(loading = !hasData, error = null) }
        viewModelScope.launch {
            runCatching { repo.robotDetail(robotId) }
                .onSuccess { d -> _state.update { it.copy(loading = false, error = null, detail = d) } }
                .onFailure { e ->
                    _state.update { st ->
                        if (st.detail != null) st.copy(loading = false)
                        else st.copy(loading = false, error = e.message ?: "Не удалось загрузить персонажа")
                    }
                }
        }
    }

    fun toggleCollect() {
        val d = _state.value.detail ?: return
        if (_state.value.togglingCollect) return
        val wasCollected = d.is_collect > 0
        val optimistic = d.copy(
            is_collect = if (wasCollected) 0 else 1,
            collect_count = (d.collect_count + if (wasCollected) -1 else 1).coerceAtLeast(0),
        )
        _state.update { it.copy(togglingCollect = true, detail = optimistic) }
        viewModelScope.launch {
            runCatching { repo.toggleCollect(robotId) }
                .onSuccess { collected ->
                    _state.update { st ->
                        val cur = st.detail
                        if (cur == null) st.copy(togglingCollect = false)
                        else st.copy(
                            togglingCollect = false,
                            detail = cur.copy(is_collect = if (collected) 1 else 0),
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            togglingCollect = false,
                            detail = d,
                            message = e.message ?: "Не удалось изменить избранное",
                        )
                    }
                }
        }
    }

    /**
     * Likes the robot. Hi Waifu only accepts a like once and has no API to remove a robot
     * like, so an already-liked robot explains that instead of sending a doomed request.
     */
    fun toggleUpvote() {
        val d = _state.value.detail ?: return
        if (_state.value.togglingUpvote) return
        if (d.is_upvote > 0) {
            _state.update {
                it.copy(message = "Лайк уже поставлен. Убрать лайк у персонажа в Hi Waifu нельзя.")
            }
            return
        }
        val optimistic = d.copy(
            is_upvote = 1,
            upvote_count = d.upvote_count + 1,
        )
        _state.update { it.copy(togglingUpvote = true, detail = optimistic) }
        viewModelScope.launch {
            runCatching { repo.upvoteRobot(robotId) }
                .onSuccess { count ->
                    _state.update { st ->
                        val cur = st.detail
                        if (cur == null) st.copy(togglingUpvote = false)
                        else st.copy(
                            togglingUpvote = false,
                            detail = cur.copy(
                                is_upvote = 1,
                                upvote_count = if (count > 0) count else cur.upvote_count,
                            ),
                        )
                    }
                }
                .onFailure { e ->
                    val msg = e.message ?: "Не удалось поставить лайк"
                    val alreadyLiked = msg.contains("уже поставили", ignoreCase = true)
                    _state.update { st ->
                        st.copy(
                            togglingUpvote = false,
                            detail = if (alreadyLiked) d.copy(is_upvote = 1) else d,
                            message = if (alreadyLiked) "Лайк уже был поставлен ранее." else msg,
                        )
                    }
                }
        }
    }

    fun openChat() {
        if (_state.value.openingChat) return
        _state.update { it.copy(openingChat = true, chatError = null) }
        viewModelScope.launch {
            runCatching { repo.createSession(robotId) }
                .onSuccess { s ->
                    _state.update { it.copy(openingChat = false) }
                    if (s.session_id > 0L) {
                        _events.emit(RobotDetailEvent.OpenChat(s.session_id, s.chat_id))
                    } else {
                        _state.update { it.copy(chatError = "Сервер не вернул идентификатор чата") }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(openingChat = false, chatError = e.message ?: "Не удалось открыть чат")
                    }
                }
        }
    }

    fun consumeChatError() {
        _state.update { it.copy(chatError = null) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    /** Loads the entries of a lorebook bound to the character (cached after the first load). */
    fun loadLorebook(id: Long) {
        if (id <= 0L) return
        val st = _state.value
        if (st.lorebookDetails.containsKey(id) || id in st.lorebookLoading) return
        _state.update {
            it.copy(lorebookLoading = it.lorebookLoading + id, lorebookErrors = it.lorebookErrors - id)
        }
        viewModelScope.launch {
            runCatching { repo.lorebookDetail(id) }
                .onSuccess { d ->
                    _state.update {
                        it.copy(
                            lorebookLoading = it.lorebookLoading - id,
                            lorebookDetails = it.lorebookDetails + (id to d),
                            lorebookErrors = it.lorebookErrors - id,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            lorebookLoading = it.lorebookLoading - id,
                            lorebookErrors = it.lorebookErrors + (id to (e.message ?: "Не удалось загрузить содержимое")),
                        )
                    }
                }
        }
    }

    /** Deletes the user's own character after confirmation; emits [RobotDetailEvent.Deleted]. */
    fun deleteRobot() {
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true, deleteError = null) }
        viewModelScope.launch {
            runCatching { repo.deleteRobot(robotId) }
                .onSuccess {
                    _state.update { it.copy(deleting = false) }
                    _events.emit(RobotDetailEvent.Deleted)
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            deleting = false,
                            deleteError = e.message ?: "Не удалось удалить персонажа",
                        )
                    }
                }
        }
    }

    fun consumeDeleteError() {
        _state.update { it.copy(deleteError = null) }
    }

    // ------------------------------------------------------------ comments

    /** Bumped every time the first page is (re)requested, so stale responses are dropped. */
    private var commentsSeq = 0

    /** Opens the comments sheet and loads the first page once. */
    fun openComments() {
        _state.update { it.copy(commentsOpen = true) }
        val st = _state.value
        if (st.comments.isEmpty() && !st.commentsLoading) loadFirstCommentsPage()
    }

    fun closeComments() {
        _state.update {
            it.copy(
                commentsOpen = false,
                commentReplyTarget = null,
                commentSendError = null,
                commentDeleteError = null,
                commentLikeError = null,
                commentTranslateError = null,
            )
        }
    }

    fun retryComments() {
        if (_state.value.commentsLoading) return
        loadFirstCommentsPage()
    }

    /** Switches between popular (1) and newest (2); drops loaded replies since order changes too. */
    fun setCommentsOrder(order: Int) {
        if (order != 1 && order != 2) return
        if (_state.value.commentsOrder == order) return
        _state.update {
            it.copy(
                commentsOrder = order,
                comments = emptyList(),
                commentsPage = 0,
                commentsHasMore = true,
                commentsError = null,
                commentsLoading = false,
                commentsLoadingMore = false,
                commentsLoaded = false,
                expandedReplies = emptySet(),
                replies = emptyMap(),
                repliesLoading = emptySet(),
                repliesLoadingMore = emptySet(),
                repliesHasMore = emptyMap(),
                repliesPage = emptyMap(),
                repliesErrors = emptyMap(),
                commentReplyTarget = null,
                commentSendError = null,
                commentDeleteError = null,
                commentLikeError = null,
                commentTranslating = emptySet(),
                commentTranslateError = null,
            )
        }
        loadFirstCommentsPage()
    }

    private fun loadFirstCommentsPage() {
        val order = _state.value.commentsOrder
        val seq = ++commentsSeq
        _state.update { it.copy(commentsLoading = true, commentsLoadingMore = false, commentsError = null) }
        viewModelScope.launch {
            val result = runCatching { repo.robotComments(robotId, page = 1, order = order) }
            _state.update { cur ->
                if (seq != commentsSeq || cur.commentsOrder != order) return@update cur
                result.fold(
                    onSuccess = { list ->
                        cur.copy(
                            commentsLoading = false,
                            comments = list,
                            commentsPage = 1,
                            commentsHasMore = list.size >= COMMENTS_PAGE_SIZE,
                            commentsLoaded = true,
                            commentsError = null,
                        )
                    },
                    onFailure = { e ->
                        cur.copy(
                            commentsLoading = false,
                            commentsError = e.message ?: "Не удалось загрузить комментарии",
                        )
                    },
                )
            }
        }
    }

    /** Loads the next comments page; the UI calls this when the list footer becomes visible. */
    fun loadMoreComments() {
        val st = _state.value
        if (st.commentsLoading || st.commentsLoadingMore || !st.commentsHasMore) return
        if (st.commentsPage < 1) return
        val order = st.commentsOrder
        val nextPage = st.commentsPage + 1
        val seq = commentsSeq
        _state.update { it.copy(commentsLoadingMore = true, commentsError = null) }
        viewModelScope.launch {
            val result = runCatching { repo.robotComments(robotId, page = nextPage, order = order) }
            _state.update { cur ->
                if (seq != commentsSeq || cur.commentsOrder != order) return@update cur
                result.fold(
                    onSuccess = { list ->
                        val known = cur.comments.mapTo(HashSet()) { it.id }
                        val fresh = list.filter { it.id == 0L || it.id !in known }
                        cur.copy(
                            commentsLoadingMore = false,
                            comments = cur.comments + fresh,
                            commentsPage = nextPage,
                            commentsHasMore = list.size >= COMMENTS_PAGE_SIZE,
                            commentsError = null,
                        )
                    },
                    onFailure = { e ->
                        cur.copy(
                            commentsLoadingMore = false,
                            commentsError = e.message ?: "Не удалось загрузить комментарии",
                        )
                    },
                )
            }
        }
    }

    /** Expands/collapses the replies of a comment; the first page loads when expanded. */
    fun toggleReplies(commentId: Long) {
        if (commentId <= 0L) return
        val st = _state.value
        if (commentId in st.expandedReplies) {
            _state.update { it.copy(expandedReplies = it.expandedReplies - commentId) }
            return
        }
        _state.update { it.copy(expandedReplies = it.expandedReplies + commentId) }
        if (st.replies[commentId] == null && commentId !in st.repliesLoading) {
            loadRepliesPage(commentId, 1)
        }
    }

    fun loadMoreReplies(commentId: Long) {
        val st = _state.value
        val loadedPage = st.repliesPage[commentId] ?: 0
        if (loadedPage < 1) return
        if (commentId in st.repliesLoading || commentId in st.repliesLoadingMore) return
        if (st.repliesHasMore[commentId] != true) return
        loadRepliesPage(commentId, loadedPage + 1)
    }

    fun retryReplies(commentId: Long) {
        if (_state.value.replies[commentId] == null) {
            _state.update { it.copy(repliesErrors = it.repliesErrors - commentId) }
            loadRepliesPage(commentId, 1)
        } else {
            loadMoreReplies(commentId)
        }
    }

    // ------------------------------------------------------------ writing comments

    /** Sets the comment the composer will reply to. */
    fun startReply(rootCommentId: Long, targetCommentId: Long, targetUserId: Long, targetAuthor: String) {
        if (rootCommentId <= 0L || targetCommentId <= 0L) return
        _state.update {
            it.copy(
                commentReplyTarget = CommentReplyTarget(
                    rootCommentId = rootCommentId,
                    targetCommentId = targetCommentId,
                    targetUserId = if (targetUserId > 0L) targetUserId else 0L,
                    targetAuthor = targetAuthor.trim().ifBlank { "Пользователь" },
                ),
                commentSendError = null,
            )
        }
    }

    fun cancelReply() {
        _state.update { it.copy(commentReplyTarget = null, commentSendError = null) }
    }

    fun clearCommentSendError() {
        if (_state.value.commentSendError != null) {
            _state.update { it.copy(commentSendError = null) }
        }
    }

    fun clearCommentDeleteError() {
        if (_state.value.commentDeleteError != null) {
            _state.update { it.copy(commentDeleteError = null) }
        }
    }

    fun clearCommentLikeError() {
        if (_state.value.commentLikeError != null) {
            _state.update { it.copy(commentLikeError = null) }
        }
    }

    fun clearCommentTranslateError() {
        if (_state.value.commentTranslateError != null) {
            _state.update { it.copy(commentTranslateError = null) }
        }
    }

    /**
     * Translates a comment or reply into the account language on demand (the same
     * endpoint the official app's «Перевести» button uses) and stores the result in
     * `tr_content` so the card switches to the translated text.
     */
    fun translateComment(commentId: Long) {
        if (commentId <= 0L) return
        if (commentId in _state.value.commentTranslating) return
        _state.update {
            it.copy(
                commentTranslating = it.commentTranslating + commentId,
                commentTranslateError = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.translateComment(commentId) }
                .onSuccess { translated ->
                    val updated = { c: RobotComment ->
                        if (c.id == commentId) c.copy(tr_content = translated) else c
                    }
                    _state.update { cur ->
                        cur.copy(
                            commentTranslating = cur.commentTranslating - commentId,
                            commentTranslateError = null,
                            comments = cur.comments.map(updated),
                            replies = cur.replies.mapValues { (_, list) -> list.map(updated) },
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            commentTranslating = it.commentTranslating - commentId,
                            commentTranslateError = e.message ?: "Не удалось перевести комментарий",
                        )
                    }
                }
        }
    }

    /**
     * Toggles the like on a top-level comment or a reply. [rootCommentId] is `0` (or the
     * comment id itself) for a top-level comment and the parent comment id for a reply.
     */
    fun toggleCommentLike(commentId: Long, rootCommentId: Long = 0L) {
        if (commentId <= 0L) return
        val st = _state.value
        if (commentId in st.commentLiking) return
        val isReply = rootCommentId > 0L && rootCommentId != commentId
        val current = if (isReply) {
            st.replies[rootCommentId]?.firstOrNull { it.id == commentId }
        } else {
            st.comments.firstOrNull { it.id == commentId }
        } ?: return
        val wasLiked = current.is_upvote > 0
        val optimistic = current.copy(
            is_upvote = if (wasLiked) 0 else 1,
            upvote_count = (current.upvote_count + if (wasLiked) -1 else 1).coerceAtLeast(0),
        )
        _state.update { cur ->
            cur.copy(
                commentLiking = cur.commentLiking + commentId,
                commentLikeError = null,
                comments = if (!isReply) {
                    cur.comments.map { if (it.id == commentId) optimistic else it }
                } else cur.comments,
                replies = if (isReply) {
                    val list = cur.replies[rootCommentId]
                    if (list != null) {
                        cur.replies + (rootCommentId to list.map { if (it.id == commentId) optimistic else it })
                    } else cur.replies
                } else cur.replies,
            )
        }
        viewModelScope.launch {
            runCatching { repo.toggleCommentUpvote(commentId) }
                .onSuccess { res ->
                    val updated = { c: RobotComment ->
                        if (c.id == commentId) {
                            c.copy(
                                is_upvote = if (res.liked) 1 else 0,
                                upvote_count = res.count,
                            )
                        } else c
                    }
                    _state.update { cur ->
                        cur.copy(
                            commentLiking = cur.commentLiking - commentId,
                            commentLikeError = null,
                            comments = if (!isReply) cur.comments.map(updated) else cur.comments,
                            replies = if (isReply) {
                                val list = cur.replies[rootCommentId]
                                if (list != null) {
                                    cur.replies + (rootCommentId to list.map(updated))
                                } else cur.replies
                            } else cur.replies,
                        )
                    }
                }
                .onFailure { e ->
                    val reverted = { c: RobotComment -> if (c.id == commentId) current else c }
                    _state.update { cur ->
                        cur.copy(
                            commentLiking = cur.commentLiking - commentId,
                            commentLikeError = e.message ?: "Не удалось изменить лайк",
                            comments = if (!isReply) cur.comments.map(reverted) else cur.comments,
                            replies = if (isReply) {
                                val list = cur.replies[rootCommentId]
                                if (list != null) {
                                    cur.replies + (rootCommentId to list.map(reverted))
                                } else cur.replies
                            } else cur.replies,
                        )
                    }
                }
        }
    }

    /**
     * Deletes the user's own comment. [rootCommentId] is `0` (or the comment id itself) for a
     * top-level comment, and the parent top-level comment id for a reply.
     */
    fun deleteComment(commentId: Long, rootCommentId: Long = 0L) {
        if (commentId <= 0L) return
        if (commentId in _state.value.commentDeleting) return
        val isReply = rootCommentId > 0L && rootCommentId != commentId
        _state.update {
            it.copy(
                commentDeleting = it.commentDeleting + commentId,
                commentDeleteError = null,
            )
        }
        viewModelScope.launch {
            val result = runCatching { repo.deleteRobotComment(commentId) }
            result.fold(
                onSuccess = {
                    _state.update { cur ->
                        if (!isReply) {
                            val existed = cur.comments.any { it.id == commentId }
                            cur.copy(
                                commentDeleting = cur.commentDeleting - commentId,
                                commentDeleteError = null,
                                comments = cur.comments.filterNot { it.id == commentId },
                                expandedReplies = cur.expandedReplies - commentId,
                                replies = cur.replies - commentId,
                                repliesLoading = cur.repliesLoading - commentId,
                                repliesLoadingMore = cur.repliesLoadingMore - commentId,
                                repliesHasMore = cur.repliesHasMore - commentId,
                                repliesPage = cur.repliesPage - commentId,
                                repliesErrors = cur.repliesErrors - commentId,
                                commentReplyTarget = cur.commentReplyTarget?.takeUnless {
                                    it.rootCommentId == commentId || it.targetCommentId == commentId
                                },
                                detail = if (existed) {
                                    cur.detail?.let { d ->
                                        d.copy(comment_count = (d.comment_count - 1).coerceAtLeast(0))
                                    }
                                } else {
                                    cur.detail
                                },
                            )
                        } else {
                            val existing = cur.replies[rootCommentId].orEmpty()
                            val existed = existing.any { it.id == commentId }
                            cur.copy(
                                commentDeleting = cur.commentDeleting - commentId,
                                commentDeleteError = null,
                                replies = cur.replies + (rootCommentId to existing.filterNot { it.id == commentId }),
                                comments = if (existed) {
                                    cur.comments.map { c ->
                                        if (c.id == rootCommentId) {
                                            c.copy(p_count = (c.p_count - 1).coerceAtLeast(0))
                                        } else {
                                            c
                                        }
                                    }
                                } else {
                                    cur.comments
                                },
                                commentReplyTarget = cur.commentReplyTarget?.takeUnless {
                                    it.targetCommentId == commentId
                                },
                            )
                        }
                    }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(
                            commentDeleting = it.commentDeleting - commentId,
                            commentDeleteError = e.message ?: "Не удалось удалить комментарий",
                        )
                    }
                },
            )
        }
    }

    /** Sends a new comment on the robot or a reply to the selected comment. */
    fun sendComment(text: String) {
        val content = text.trim()
        if (content.isEmpty()) {
            _state.update { it.copy(commentSendError = "Введите текст комментария") }
            return
        }
        val st = _state.value
        if (st.commentSending) return
        val target = st.commentReplyTarget
        val hadReplies = target != null && st.replies.containsKey(target.rootCommentId)
        _state.update { it.copy(commentSending = true, commentSendError = null) }
        viewModelScope.launch {
            val result = runCatching {
                repo.sendRobotComment(
                    robotId = robotId,
                    comment = content,
                    replyToCommentId = target?.targetCommentId ?: 0L,
                    atUserId = target?.targetUserId ?: 0L,
                )
            }
            result.fold(
                onSuccess = { created ->
                    _state.update { cur ->
                        if (target == null) {
                            val alreadyThere = created.id != 0L && cur.comments.any { it.id == created.id }
                            val list = if (alreadyThere) cur.comments else listOf(created) + cur.comments
                            cur.copy(
                                commentSending = false,
                                commentSendError = null,
                                commentSentTick = cur.commentSentTick + 1,
                                comments = list,
                                commentsLoaded = true,
                                commentsPage = maxOf(cur.commentsPage, 1),
                                detail = cur.detail?.let { d -> d.copy(comment_count = d.comment_count + 1) },
                            )
                        } else {
                            val existing = cur.replies[target.rootCommentId].orEmpty()
                            val alreadyThere = created.id != 0L && existing.any { it.id == created.id }
                            val repliesNew = if (alreadyThere) existing else existing + created
                            cur.copy(
                                commentSending = false,
                                commentSendError = null,
                                commentSentTick = cur.commentSentTick + 1,
                                commentReplyTarget = null,
                                expandedReplies = cur.expandedReplies + target.rootCommentId,
                                replies = cur.replies + (target.rootCommentId to repliesNew),
                                repliesErrors = cur.repliesErrors - target.rootCommentId,
                                comments = cur.comments.map { c ->
                                    if (c.id == target.rootCommentId) c.copy(p_count = c.p_count + 1) else c
                                },
                            )
                        }
                    }
                    if (target != null && !hadReplies) {
                        // The new reply is shown immediately; merge the already existing
                        // replies from the server behind it.
                        loadRepliesPage(target.rootCommentId, 1, allowExisting = true)
                    }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(
                            commentSending = false,
                            commentSendError = e.message ?: "Не удалось отправить комментарий",
                        )
                    }
                },
            )
        }
    }

    private fun loadRepliesPage(commentId: Long, page: Int, allowExisting: Boolean = false) {
        val st = _state.value
        val order = st.commentsOrder
        val first = page <= 1
        if (first) {
            if (commentId in st.repliesLoading) return
            if (!allowExisting && st.replies.containsKey(commentId)) return
            _state.update {
                it.copy(
                    repliesLoading = it.repliesLoading + commentId,
                    repliesErrors = it.repliesErrors - commentId,
                )
            }
        } else {
            if (commentId in st.repliesLoading || commentId in st.repliesLoadingMore) return
            if (st.repliesHasMore[commentId] != true) return
            _state.update {
                it.copy(
                    repliesLoadingMore = it.repliesLoadingMore + commentId,
                    repliesErrors = it.repliesErrors - commentId,
                )
            }
        }
        val seq = commentsSeq
        viewModelScope.launch {
            val result = runCatching { repo.commentReplies(commentId, robotId, page = page, order = order) }
            _state.update { cur ->
                if (seq != commentsSeq || cur.commentsOrder != order) return@update cur
                result.fold(
                    onSuccess = { list ->
                        val prev = cur.replies[commentId].orEmpty()
                        val merged = if (first) {
                            // Refresh with the server's first page while preserving optimistic
                            // replies that are still awaiting moderation on the server.
                            val serverIds = list.mapNotNull { it.id.takeIf { id -> id != 0L } }.toSet()
                            val localOnly = prev.filter { it.id == 0L || it.id !in serverIds }
                            list + localOnly
                        } else {
                            val known = prev.mapTo(HashSet()) { it.id }
                            prev + list.filter { it.id == 0L || it.id !in known }
                        }
                        cur.copy(
                            repliesLoading = cur.repliesLoading - commentId,
                            repliesLoadingMore = cur.repliesLoadingMore - commentId,
                            replies = cur.replies + (commentId to merged),
                            repliesPage = cur.repliesPage + (commentId to page),
                            repliesHasMore = cur.repliesHasMore + (commentId to (list.size >= COMMENTS_PAGE_SIZE)),
                            repliesErrors = cur.repliesErrors - commentId,
                        )
                    },
                    onFailure = { e ->
                        cur.copy(
                            repliesLoading = cur.repliesLoading - commentId,
                            repliesLoadingMore = cur.repliesLoadingMore - commentId,
                            repliesErrors = cur.repliesErrors + (commentId to (e.message ?: "Не удалось загрузить ответы")),
                        )
                    },
                )
            }
        }
    }

    private companion object {
        /** The server returns 15 comments/replies per page. */
        const val COMMENTS_PAGE_SIZE = 15
    }
}

/** Some definitions only expose the prompt inside the `pre_fields` JSON string. */
private fun promptFromPreFields(detail: RobotDetail): String {
    val raw = detail.pre_fields.asString()?.takeIf { it.isNotBlank() } ?: return ""
    return runCatching {
        val obj = Json.parseToJsonElement(raw) as? JsonObject ?: return ""
        val el = obj["conversations"] ?: obj["prompt"] ?: obj["example_dialogue"] ?: return ""
        (el as? JsonPrimitive)?.contentOrNull.orEmpty()
    }.getOrDefault("")
}

@Composable
fun RobotDetailScreen(
    robotId: Long,
    currentUserId: Long,
    onBack: () -> Unit,
    onOpenChat: (sessionId: Long, chatId: String) -> Unit,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onOpenProfile: (Long) -> Unit = {},
    onDeleted: () -> Unit = onBack,
) {
    val vm: RobotDetailViewModel = rememberContainerVm(key = "robot_$robotId") {
        RobotDetailViewModel(it.repo, robotId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.reload()
    }
    LaunchedEffect(Unit) {
        vm.events.collect { ev ->
            when (ev) {
                is RobotDetailEvent.OpenChat -> onOpenChat(ev.sessionId, ev.chatId)
                RobotDetailEvent.Deleted -> onDeleted()
            }
        }
    }
    LaunchedEffect(state.chatError) {
        val err = state.chatError
        if (err != null) {
            snackbar.showSnackbar(err)
            vm.consumeChatError()
        }
    }
    LaunchedEffect(state.deleteError) {
        val err = state.deleteError
        if (err != null) {
            confirmDelete = false
            snackbar.showSnackbar(err)
            vm.consumeDeleteError()
        }
    }
    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    if (confirmDelete && state.detail != null) {
        AlertDialog(
            onDismissRequest = { if (!state.deleting) confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error) },
            title = { Text("Удалить персонажа?") },
            text = {
                Text(
                    "Персонаж «${state.detail?.robot_name.orEmpty()}» и его настройки будут удалены " +
                        "из вашего профиля. Это действие нельзя отменить.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!state.deleting) {
                            vm.deleteRobot()
                        }
                    },
                    enabled = !state.deleting,
                ) {
                    if (state.deleting) {
                        LoadingIndicator(modifier = Modifier.size(16.dp), color = colors.error)
                        Spacer(Modifier.width(6.dp))
                        Text("Удаляю…", color = colors.error)
                    } else {
                        Text("Удалить", color = colors.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, enabled = !state.deleting) {
                    Text("Отмена")
                }
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        val wideLayout = maxWidth >= 760.dp
        val detail = state.detail
        val copyPrompt: (String) -> Unit = { text ->
            clipboard.setText(AnnotatedString(text))
            scope.launch { snackbar.showSnackbar("Промпт скопирован") }
        }
        when {
            detail != null -> {
                val isOwn = currentUserId > 0L && detail.user_id == currentUserId
                if (wideLayout) {
                    DetailWideContent(
                        detail = detail,
                        isOwn = isOwn,
                        paneWidth = (maxWidth * 0.36f).coerceIn(340.dp, 440.dp),
                        lorebookDetails = state.lorebookDetails,
                        lorebookLoading = state.lorebookLoading,
                        lorebookErrors = state.lorebookErrors,
                        onLoadLorebook = { vm.loadLorebook(it) },
                        onOpenComments = { vm.openComments() },
                        onOpenProfile = onOpenProfile,
                        onCopyPrompt = copyPrompt,
                        upvoted = detail.is_upvote > 0,
                        togglingUpvote = state.togglingUpvote,
                        onToggleUpvote = { vm.toggleUpvote() },
                        openingChat = state.openingChat,
                        deleting = state.deleting,
                        onEdit = onEdit,
                        onClone = onClone,
                        onOpenChat = { vm.openChat() },
                        onDeleteRobot = { confirmDelete = true },
                    )
                } else {
                    DetailContent(
                        detail = detail,
                        isOwn = isOwn,
                        heroHeight = if (maxWidth >= 600.dp) 300.dp else 400.dp,
                        lorebookDetails = state.lorebookDetails,
                        lorebookLoading = state.lorebookLoading,
                        lorebookErrors = state.lorebookErrors,
                        onLoadLorebook = { vm.loadLorebook(it) },
                        onOpenComments = { vm.openComments() },
                        onOpenProfile = onOpenProfile,
                        onCopyPrompt = copyPrompt,
                        upvoted = detail.is_upvote > 0,
                        togglingUpvote = state.togglingUpvote,
                        onToggleUpvote = { vm.toggleUpvote() },
                    )
                }
            }

            state.loading -> LoadingBox(Modifier.fillMaxSize())

            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Не удалось загрузить персонажа",
                    subtitle = state.error,
                    actionText = "Повторить",
                    onAction = { vm.reload() },
                    primaryAction = true,
                )
            }
        }

        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = colors.surfaceContainerHighest.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(10.dp)
                .size(44.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
            }
        }

        if (detail != null) {
            val collected = detail.is_collect > 0
            Surface(
                onClick = { vm.toggleCollect() },
                shape = CircleShape,
                color = if (collected) colors.primaryContainer.copy(alpha = 0.95f)
                else colors.surfaceContainerHighest.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(44.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (collected) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (collected) "Убрать из избранного" else "В избранное",
                        tint = if (collected) colors.onPrimaryContainer else colors.onSurface,
                    )
                }
            }

            if (!wideLayout) {
                val isOwn = currentUserId > 0L && detail.user_id == currentUserId
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, colors.surface.copy(alpha = 0.92f), colors.surface),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RobotActionButtons(
                        isOwn = isOwn,
                        openingChat = state.openingChat,
                        deleting = state.deleting,
                        onEdit = onEdit,
                        onClone = onClone,
                        onOpenChat = { vm.openChat() },
                        onDeleteRobot = { confirmDelete = true },
                        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (wideLayout) 24.dp else 150.dp, start = 8.dp, end = 8.dp),
        )
    }

    if (state.commentsOpen) {
        CommentsSheet(
            commentCount = state.detail?.comment_count ?: 0,
            currentUserId = currentUserId,
            state = state,
            onDismiss = { vm.closeComments() },
            onOrderChange = { vm.setCommentsOrder(it) },
            onOpenProfile = { userId ->
                vm.closeComments()
                if (userId > 0L) onOpenProfile(userId)
            },
            onRetry = { vm.retryComments() },
            onLoadMore = { vm.loadMoreComments() },
            onToggleReplies = { vm.toggleReplies(it) },
            onLoadMoreReplies = { vm.loadMoreReplies(it) },
            onRetryReplies = { vm.retryReplies(it) },
            onSendComment = { vm.sendComment(it) },
            onDeleteComment = { commentId, rootCommentId ->
                vm.deleteComment(commentId, rootCommentId)
            },
            onClearDeleteError = { vm.clearCommentDeleteError() },
            onToggleCommentLike = { commentId, rootCommentId ->
                vm.toggleCommentLike(commentId, rootCommentId)
            },
            onClearLikeError = { vm.clearCommentLikeError() },
            onTranslateComment = { vm.translateComment(it) },
            onClearTranslateError = { vm.clearCommentTranslateError() },
            onStartReply = { rootId, targetId, targetUserId, targetAuthor ->
                vm.startReply(rootId, targetId, targetUserId, targetAuthor)
            },
            onCancelReply = { vm.cancelReply() },
            onClearSendError = { vm.clearCommentSendError() },
        )
    }
}

@Composable
private fun DetailWideContent(
    detail: RobotDetail,
    isOwn: Boolean,
    paneWidth: Dp,
    lorebookDetails: Map<Long, LorebookDetail>,
    lorebookLoading: Set<Long>,
    lorebookErrors: Map<Long, String>,
    onLoadLorebook: (Long) -> Unit,
    onOpenComments: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onCopyPrompt: (String) -> Unit,
    upvoted: Boolean,
    togglingUpvote: Boolean,
    onToggleUpvote: () -> Unit,
    openingChat: Boolean,
    deleting: Boolean,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onOpenChat: () -> Unit,
    onDeleteRobot: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(paneWidth)
                .fillMaxHeight()
                .background(colors.surface),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 58.dp, bottom = 12.dp),
            ) {
                RobotHeroArt(
                    detail = detail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(26.dp)),
                    withFade = false,
                )
                Spacer(Modifier.height(14.dp))
                DetailHeaderContent(
                    detail = detail,
                    isOwn = isOwn,
                    onOpenComments = onOpenComments,
                    onOpenProfile = onOpenProfile,
                    upvoted = upvoted,
                    togglingUpvote = togglingUpvote,
                    onToggleUpvote = onToggleUpvote,
                    twoRowStats = true,
                )
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            RobotActionButtons(
                isOwn = isOwn,
                openingChat = openingChat,
                deleting = deleting,
                onEdit = onEdit,
                onClone = onClone,
                onOpenChat = onOpenChat,
                onDeleteRobot = onDeleteRobot,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(colors.outlineVariant.copy(alpha = 0.55f)),
        )
        Box(Modifier.weight(1f).fillMaxHeight()) {
            DetailContent(
                detail = detail,
                isOwn = isOwn,
                lorebookDetails = lorebookDetails,
                lorebookLoading = lorebookLoading,
                lorebookErrors = lorebookErrors,
                onLoadLorebook = onLoadLorebook,
                onOpenComments = onOpenComments,
                onOpenProfile = onOpenProfile,
                onCopyPrompt = onCopyPrompt,
                sectionsOnly = true,
            )
        }
    }
}

@Composable
private fun DetailContent(
    detail: RobotDetail,
    isOwn: Boolean,
    lorebookDetails: Map<Long, LorebookDetail>,
    lorebookLoading: Set<Long>,
    lorebookErrors: Map<Long, String>,
    onLoadLorebook: (Long) -> Unit,
    onOpenComments: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onCopyPrompt: (String) -> Unit,
    heroHeight: Dp = 400.dp,
    sectionsOnly: Boolean = false,
    upvoted: Boolean = false,
    togglingUpvote: Boolean = false,
    onToggleUpvote: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val promptText = detail.conversations.ifBlank { promptFromPreFields(detail) }
    val memoryCards = detail.attributes.filter { it.key.isNotBlank() || it.value.isNotBlank() }
    val otherLangs = detail.other_lang_versions.filter { it.hasContent }
    LazyColumn(
        modifier = if (sectionsOnly) {
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        } else {
            Modifier.fillMaxSize()
        },
        contentPadding = PaddingValues(bottom = if (sectionsOnly) 24.dp else 230.dp),
    ) {
        if (!sectionsOnly) {
            item(key = "hero") {
                RobotHeroArt(
                    detail = detail,
                    modifier = Modifier.fillMaxWidth().height(heroHeight),
                    withFade = true,
                )
            }
        }
        item(key = "body") {
            Column(
                Modifier.padding(
                    start = if (sectionsOnly) 24.dp else 16.dp,
                    end = if (sectionsOnly) 24.dp else 16.dp,
                    top = if (sectionsOnly) 58.dp else 0.dp,
                ),
            ) {
                if (!sectionsOnly) {
                    DetailHeaderContent(
                        detail = detail,
                        isOwn = isOwn,
                        onOpenComments = onOpenComments,
                        onOpenProfile = onOpenProfile,
                        upvoted = upvoted,
                        togglingUpvote = togglingUpvote,
                        onToggleUpvote = onToggleUpvote,
                    )
                }
                if (detail.robot_description.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Описание",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    MarkupText(
                        text = detail.robot_description.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }

                // ---- memory cards (attributes: key -> value facts about the character)
                if (memoryCards.isNotEmpty() || isOwn) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Карточки памяти",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (memoryCards.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = colors.surfaceContainerLow,
                        ) {
                            Text(
                                text = "Карточки памяти не заполнены. Добавьте их в редакторе персонажа.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            memoryCards.forEach { attr ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = colors.surfaceContainerLow,
                                ) {
                                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                        if (attr.key.isNotBlank()) {
                                            Text(
                                                text = attr.key,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (attr.value.isNotBlank()) Spacer(Modifier.height(2.dp))
                                        }
                                        if (attr.value.isNotBlank()) {
                                            MarkupText(
                                                text = attr.value.trim(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Первое сообщение",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = colors.surfaceContainerLow,
                ) {
                    MarkupText(
                        text = detail.greeting.trim().ifBlank { "…" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                // ---- prompt / definition
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Промпт персонажа",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (promptText.isNotBlank()) {
                        IconButton(onClick = { onCopyPrompt(promptText) }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Скопировать промпт",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (promptText.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = colors.surfaceContainerLow,
                    ) {
                        MarkupText(
                            text = promptText.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = colors.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isOwn) "Промпт не заполнен. Добавьте его в редакторе персонажа."
                                else "Автор не открыл промпт этого персонажа.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                // ---- usage guide
                if (detail.guide_for_use.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Руководство по использованию",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = colors.surfaceContainerLow,
                    ) {
                        MarkupText(
                            text = detail.guide_for_use.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                // ---- lorebooks: expandable cards with the loaded entries
                if (detail.lorebooks.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Lorebook",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Записи, которые подключаются к контексту по ключевым словам. " +
                            "Нажмите на карточку, чтобы посмотреть её содержимое.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        detail.lorebooks.forEach { lb ->
                            LorebookCard(
                                item = lb,
                                detail = lorebookDetails[lb.id],
                                loading = lb.id in lorebookLoading,
                                error = lorebookErrors[lb.id],
                                onLoad = { onLoadLorebook(lb.id) },
                            )
                        }
                    }
                }

                // ---- scene moments
                if (detail.scene_images.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Моменты",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        detail.scene_images.forEach { img ->
                            Column(Modifier.width(120.dp)) {
                                AsyncImage(
                                    model = img.image_url,
                                    contentDescription = img.triggerText,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                if (img.triggerText.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = img.triggerText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // ---- saved snapshots of the fields in other languages (`other_lang`)
                if (otherLangs.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Другие языки",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Снимки полей персонажа на других языках, которые хранит сервер. " +
                            "Нажмите на карточку, чтобы посмотреть текст.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherLangs.forEach { version ->
                            OtherLangCard(version)
                        }
                    }
                }

                // ---- everything else the server knows about the character
                val sourceId = (detail.source_robots_id as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
                val infoRows = buildList {
                    add("ID персонажа" to detail.robots_id.toString())
                    val author = buildString {
                        append(detail.user_name.ifBlank { "—" })
                        if (detail.user_id > 0L) append(" · ID ${detail.user_id}")
                    }
                    add("Автор" to author)
                    if (detail.created_at.isNotBlank()) add("Создан" to detail.created_at)
                    if (detail.default_language.isNotBlank()) {
                        add("Язык оригинала" to detail.default_language.uppercase())
                    }
                    add(
                        "Видимость" to when (detail.visibility) {
                            1 -> "Публичный"
                            0 -> "Приватный"
                            else -> detail.visibility.toString()
                        },
                    )
                    add(
                        "Промпт для других" to if (detail.definition_visibility == 1) "Открыт" else "Скрыт",
                    )
                    add(
                        "Пол" to when (detail.gender) {
                            1 -> "Мужской"
                            2 -> "Женский"
                            else -> "Не указан"
                        },
                    )
                    add("Рейтинг 18+" to if (detail.nsfw > 0) "Да" else "Нет")
                    val voiceId = detail.voiceIdInt()
                    if (detail.voice_name.isNotBlank() || voiceId > 0) {
                        val voice = when {
                            detail.voice_name.isNotBlank() && voiceId > 0 -> "${detail.voice_name} · ID $voiceId"
                            detail.voice_name.isNotBlank() -> detail.voice_name
                            else -> "ID $voiceId"
                        }
                        add("Голос" to voice)
                    }
                    if (detail.musicTitle.isNotBlank() || detail.background_music_id != null) {
                        val music = when {
                            detail.musicTitle.isNotBlank() && detail.background_music_id != null ->
                                "${detail.musicTitle} · ID ${detail.background_music_id}"
                            detail.musicTitle.isNotBlank() -> detail.musicTitle
                            else -> "ID ${detail.background_music_id}"
                        }
                        add("Фоновая музыка" to music)
                    }
                    if (sourceId != null && sourceId > 0L) add("Клон персонажа" to "ID $sourceId")
                    if (detail.share_count > 0) add("Репостов" to detail.share_count.toString())
                    if (otherLangs.isNotEmpty()) {
                        add(
                            "Другие языки" to otherLangs.joinToString(", ") {
                                val code = it.lang.uppercase()
                                val label = languageLabel(it.lang)
                                if (label.equals(code, ignoreCase = true)) code else "$label ($code)"
                            },
                        )
                    }
                    add(
                        "Служебные коды" to
                            "статус ${detail.status} · аудит ${detail.audit_status} · AI ${detail.is_ai}",
                    )
                }
                if (infoRows.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Все данные персонажа",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = colors.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            infoRows.forEach { (label, value) ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.weight(0.42f),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(0.58f),
                                    )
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
private fun RobotHeroArt(
    detail: RobotDetail,
    modifier: Modifier = Modifier,
    withFade: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val heroImage = detail.avatar.ifBlank { detail.background_image.orEmpty() }
    Box(modifier) {
        if (heroImage.isNotBlank()) {
            AsyncImage(
                model = heroImage,
                contentDescription = detail.robot_name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(colors.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(96.dp),
                )
            }
        }
        if (withFade) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x66000000),
                            0.45f to Color.Transparent,
                            0.8f to colors.surface.copy(alpha = 0.55f),
                            1f to colors.surface,
                        ),
                    ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHeaderContent(
    detail: RobotDetail,
    isOwn: Boolean,
    onOpenComments: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    modifier: Modifier = Modifier,
    upvoted: Boolean = false,
    togglingUpvote: Boolean = false,
    onToggleUpvote: () -> Unit = {},
    twoRowStats: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(
            text = detail.robot_name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onSurface,
        )
        if (detail.scene.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = plainPreview(detail.scene),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }

        val stats = listOf(
            RobotStat(Icons.Rounded.ChatBubble, formatCount(detail.chat_num), "чатов"),
            RobotStat(Icons.Rounded.MusicNote, formatCount(detail.message_num), "сообщений"),
            RobotStat(
                icon = if (upvoted) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                value = formatCount(detail.upvote_count.toLong()),
                label = if (upvoted) "мой лайк" else "лайк",
                isLike = true,
            ),
            RobotStat(Icons.Rounded.Star, formatCount(detail.collect_count.toLong()), "в избранном"),
        )
        val likePill: @Composable (RobotStat, Modifier) -> Unit = { stat, mod ->
            StatPill(
                icon = stat.icon,
                value = stat.value,
                label = stat.label,
                modifier = mod,
                onClick = onToggleUpvote,
                enabled = !togglingUpvote,
                active = upvoted,
                contentDescription = if (upvoted) "Лайк уже поставлен" else "Поставить лайк персонажу",
            )
        }
        val statPill: @Composable (RobotStat, Modifier) -> Unit = { stat, mod ->
            if (stat.isLike) {
                likePill(stat, mod)
            } else {
                StatPill(
                    icon = stat.icon,
                    value = stat.value,
                    label = stat.label,
                    modifier = mod,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (twoRowStats) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { stat ->
                            statPill(stat, Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.forEach { stat ->
                    statPill(stat, Modifier.weight(1f))
                }
            }
        }

        // ---- people's comments: open in a bottom sheet
        Spacer(Modifier.height(12.dp))
        Surface(
            onClick = onOpenComments,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.primaryContainer,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (detail.comment_count > 0) {
                            "Комментарии · ${formatCount(detail.comment_count.toLong())}"
                        } else {
                            "Комментарии"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = if (detail.comment_count > 0) "Посмотреть, что пишут люди"
                        else "Пока никто не комментировал — можно заглянуть",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Открыть комментарии",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        val chips = ArrayList<Pair<String, Boolean>>() // name to isCategory
        detail.categories.forEach { c -> if (c.name.isNotBlank() && c.name != "all") chips.add(c.name to true) }
        detail.tags.forEach { t -> if (t.name.isNotBlank()) chips.add(t.name to false) }
        if (chips.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chips.forEach { (name, isCategory) ->
                    Surface(
                        shape = CircleShape,
                        color = if (isCategory) colors.primaryContainer else colors.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (isCategory) name else "#$name",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCategory) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        val authorId = detail.user_id
        if (detail.user_name.isNotBlank() || detail.user_avatar.isNotBlank() || authorId > 0L) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = authorId > 0L) { onOpenProfile(authorId) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    url = detail.user_avatar,
                    size = 34.dp,
                    fallbackIcon = Icons.Rounded.Person,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isOwn) "Автор · это вы" else "Автор",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = detail.user_name.ifBlank { "Неизвестный автор" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (authorId > 0L) {
                    Text(
                        text = "Профиль",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Открыть профиль автора",
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // ---- voice / music info
        if (detail.voice_name.isNotBlank() || detail.voice_url.isNotBlank() || detail.musicTitle.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (detail.voice_name.isNotBlank()) {
                    InfoLine(Icons.Rounded.RecordVoiceOver, "Голос: ${detail.voice_name}")
                }
                if (detail.musicTitle.isNotBlank()) {
                    InfoLine(Icons.Rounded.MusicNote, "Фоновая музыка: ${detail.musicTitle}")
                }
            }
        }
    }
}

@Composable
private fun RobotActionButtons(
    isOwn: Boolean,
    openingChat: Boolean,
    deleting: Boolean,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onOpenChat: () -> Unit,
    onDeleteRobot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isOwn) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Редактировать", maxLines = 1, softWrap = false)
                }
            }
            OutlinedButton(
                onClick = onClone,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Клонировать", maxLines = 1, softWrap = false)
            }
        }
        Button(
            onClick = onOpenChat,
            enabled = !openingChat,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            if (openingChat) {
                LoadingIndicator(modifier = Modifier.size(22.dp), color = colors.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text("Открываю чат…", style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Начать чат", style = MaterialTheme.typography.titleMedium)
            }
        }
        if (isOwn) {
            TextButton(
                onClick = onDeleteRobot,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Удалить персонажа", color = colors.error)
            }
        }
    }
}

@Composable
private fun LorebookCard(
    item: LorebookItem,
    detail: LorebookDetail?,
    loading: Boolean,
    error: String?,
    onLoad: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded && detail == null && error == null && !loading) onLoad()
    }
    Surface(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title.ifBlank { "Без названия" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    val count = detail?.entries?.size ?: item.entry_count
                    Text(
                        text = when {
                            item.description.isNotBlank() && !expanded ->
                                "${item.description} · $count зап."
                            else -> "$count зап."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = if (expanded) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Показать содержимое",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (expanded) {
                if (item.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                when {
                    loading && detail == null -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                        LoadingIndicator(modifier = Modifier.size(18.dp), color = colors.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Загружаю карточки…",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    error != null && detail == null -> Column {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                        Spacer(Modifier.height(2.dp))
                        TextButton(
                            onClick = onLoad,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                        ) { Text("Повторить") }
                    }

                    detail != null -> {
                        val entries = detail.entries
                        if (entries.isEmpty()) {
                            Text(
                                text = "В этом lorebook пока нет записей.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                entries.forEach { entry ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.surfaceContainerHigh,
                                    ) {
                                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            if (entry.title.isNotBlank()) {
                                                Text(
                                                    text = entry.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.onSurface,
                                                )
                                            }
                                            val keys = entry.keywords
                                                .flatMap { it.split(",") }
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                            if (keys.isNotEmpty()) {
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "Ключи: ${keys.joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary,
                                                )
                                            }
                                            if (entry.content.isNotBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                MarkupText(
                                                    text = entry.content.trim(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurface,
                                                )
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
}

@Composable
private fun OtherLangCard(version: OtherLangVersion) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember(version.lang) { mutableStateOf(false) }
    val available = buildList {
        if (version.robot_name.isNotBlank()) add("имя")
        if (version.scene.isNotBlank()) add("сцена")
        if (version.robot_description.isNotBlank()) add("описание")
        if (version.greeting.isNotBlank()) add("приветствие")
        if (version.conversations.isNotBlank()) add("промпт")
        if (version.guide_for_use.isNotBlank()) add("руководство")
        if (version.attributes.any { it.key.isNotBlank() || it.value.isNotBlank() }) add("память")
    }
    Surface(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${languageLabel(version.lang)} · ${version.lang.uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = available.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = if (expanded) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Показать текст",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OtherLangTextField("Имя персонажа", version.robot_name, markup = false)
                    OtherLangTextField("Сцена", version.scene, markup = false)
                    OtherLangTextField("Описание", version.robot_description, markup = true)
                    OtherLangTextField("Приветствие", version.greeting, markup = true)
                    OtherLangTextField("Промпт", version.conversations, markup = true)
                    OtherLangTextField("Руководство", version.guide_for_use, markup = true)
                    val attrs = version.attributes.filter { it.key.isNotBlank() || it.value.isNotBlank() }
                    if (attrs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Карточки памяти",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            attrs.forEach { attr ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceContainerHigh,
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        if (attr.key.isNotBlank()) {
                                            Text(
                                                text = attr.key,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (attr.value.isNotBlank()) Spacer(Modifier.height(2.dp))
                                        }
                                        if (attr.value.isNotBlank()) {
                                            MarkupText(
                                                text = attr.value.trim(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurface,
                                            )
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
private fun OtherLangTextField(label: String, text: String, markup: Boolean) {
    if (text.isNotBlank()) {
        val colors = MaterialTheme.colorScheme
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            if (markup) {
                MarkupText(
                    text = text.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            } else {
                Text(
                    text = text.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- comments sheet

private data class PendingCommentDelete(
    val commentId: Long,
    val rootCommentId: Long,
    val isReply: Boolean,
    val preview: String,
)

@Composable
private fun CommentsSheet(
    commentCount: Int,
    currentUserId: Long,
    state: RobotDetailUiState,
    onDismiss: () -> Unit,
    onOrderChange: (Int) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleReplies: (Long) -> Unit,
    onLoadMoreReplies: (Long) -> Unit,
    onRetryReplies: (Long) -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (commentId: Long, rootCommentId: Long) -> Unit,
    onClearDeleteError: () -> Unit,
    onToggleCommentLike: (commentId: Long, rootCommentId: Long) -> Unit,
    onClearLikeError: () -> Unit,
    onTranslateComment: (Long) -> Unit,
    onClearTranslateError: () -> Unit,
    onStartReply: (rootCommentId: Long, targetCommentId: Long, targetUserId: Long, targetAuthor: String) -> Unit,
    onCancelReply: () -> Unit,
    onClearSendError: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val total = maxOf(commentCount, state.comments.size)
    var text by rememberSaveable { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<PendingCommentDelete?>(null) }
    val focusRequester = remember { FocusRequester() }
    val replyTarget = state.commentReplyTarget
    val canSend = text.isNotBlank() && !state.commentSending
    LaunchedEffect(state.commentSentTick) {
        if (state.commentSentTick > 0) text = ""
    }
    LaunchedEffect(replyTarget) {
        if (replyTarget != null) runCatching { focusRequester.requestFocus() }
    }
    pendingDelete?.let { target ->
        val preview = target.preview.trim().replace(Regex("\\s+"), " ").let {
            if (it.length > 120) it.take(120).trimEnd() + "…" else it
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error) },
            title = { Text(if (target.isReply) "Удалить ответ?" else "Удалить комментарий?") },
            text = {
                Text(
                    if (preview.isBlank()) "Это действие нельзя отменить."
                    else "«$preview»\n\nЭто действие нельзя отменить.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteComment(target.commentId, target.rootCommentId)
                    },
                ) { Text("Удалить", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            },
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f),
            contentAlignment = Alignment.TopCenter,
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .imePadding()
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
                    text = if (total > 0) "Комментарии · ${formatCount(total.toLong())}" else "Комментарии",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }
            Spacer(Modifier.height(4.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = listOf(1 to "Популярные", 2 to "Новые")
                options.forEachIndexed { index, (order, label) ->
                    SegmentedButton(
                        selected = state.commentsOrder == order,
                        onClick = { onOrderChange(order) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        label = { Text(label) },
                    )
                }
            }
            if (state.commentDeleteError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.commentDeleteError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearDeleteError) { Text("Ок") }
                }
            }
            if (state.commentLikeError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.commentLikeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearLikeError) { Text("Ок") }
                }
            }
            if (state.commentTranslateError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.commentTranslateError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearTranslateError) { Text("Ок") }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when {
                    state.commentsLoading && state.comments.isEmpty() -> {
                        LoadingBox(Modifier.align(Alignment.Center))
                    }

                    state.comments.isEmpty() && state.commentsError != null -> {
                        MessageState(
                            icon = Icons.Rounded.CloudOff,
                            title = "Не удалось загрузить комментарии",
                            subtitle = state.commentsError,
                            actionText = "Повторить",
                            onAction = onRetry,
                            primaryAction = true,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    state.commentsLoaded && state.comments.isEmpty() -> {
                        MessageState(
                            icon = Icons.Rounded.Forum,
                            title = "Комментариев пока нет",
                            subtitle = "Здесь появятся комментарии людей к этому персонажу.",
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    state.comments.isEmpty() -> {
                        LoadingBox(Modifier.align(Alignment.Center))
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(
                                items = state.comments,
                                key = { index, comment -> "comment_${comment.id}_$index" },
                            ) { _, comment ->
                                CommentCard(
                                    comment = comment,
                                    currentUserId = currentUserId,
                                    deletingIds = state.commentDeleting,
                                    likingIds = state.commentLiking,
                                    translatingIds = state.commentTranslating,
                                    onToggleLike = onToggleCommentLike,
                                    onTranslate = onTranslateComment,
                                    expanded = comment.id in state.expandedReplies,
                                    replies = state.replies[comment.id],
                                    repliesLoadingMore = comment.id in state.repliesLoadingMore,
                                    repliesHasMore = state.repliesHasMore[comment.id] == true,
                                    repliesError = state.repliesErrors[comment.id],
                                    onToggleReplies = { onToggleReplies(comment.id) },
                                    onLoadMoreReplies = { onLoadMoreReplies(comment.id) },
                                    onRetryReplies = { onRetryReplies(comment.id) },
                                    onOpenProfile = onOpenProfile,
                                    onReply = { onStartReply(comment.id, comment.id, 0L, comment.authorName) },
                                    onReplyToReply = { reply ->
                                        onStartReply(comment.id, reply.id, reply.user_id, reply.authorName)
                                    },
                                    onDelete = {
                                        pendingDelete = PendingCommentDelete(
                                            commentId = comment.id,
                                            rootCommentId = 0L,
                                            isReply = false,
                                            preview = comment.displayText,
                                        )
                                    },
                                    onDeleteReply = { reply ->
                                        pendingDelete = PendingCommentDelete(
                                            commentId = reply.id,
                                            rootCommentId = comment.id,
                                            isReply = true,
                                            preview = reply.displayText,
                                        )
                                    },
                                )
                            }
                            if (state.commentsLoaded && state.commentsHasMore) {
                                item(key = "comments_footer") {
                                    CommentsFooter(
                                        page = state.commentsPage,
                                        loadingMore = state.commentsLoadingMore,
                                        error = state.commentsError,
                                        onLoadMore = onLoadMore,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(8.dp))
            if (replyTarget != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Reply,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ответ для ${replyTarget.targetAuthor}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onCancelReply,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Отменить ответ",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        if (state.commentSendError != null) onClearSendError()
                    },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    enabled = !state.commentSending,
                    placeholder = {
                        Text(
                            text = if (replyTarget != null) "Ответить ${replyTarget.targetAuthor}…"
                            else "Написать комментарий…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outlineVariant,
                        focusedContainerColor = colors.surfaceContainerLow,
                        unfocusedContainerColor = colors.surfaceContainerLow,
                        disabledContainerColor = colors.surfaceContainerLow,
                    ),
                )
                FilledIconButton(
                    onClick = {
                        if (canSend) onSendComment(text)
                    },
                    enabled = canSend,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                ) {
                    if (state.commentSending) {
                        LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LocalContentColor.current,
                        )
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = "Отправить")
                    }
                }
            }
            if (state.commentSendError != null) {
                Text(
                    text = state.commentSendError,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.error,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        }
    }
}

@Composable
private fun CommentsFooter(
    page: Int,
    loadingMore: Boolean,
    error: String?,
    onLoadMore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Load the next page as soon as the footer is composed. After a successful page the
    // page number changes, so the effect fires again for the page after it.
    LaunchedEffect(page) {
        if (error == null && !loadingMore) onLoadMore()
    }
    when {
        loadingMore -> Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LoadingIndicator(modifier = Modifier.size(18.dp), color = colors.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Загружаю ещё…",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        error != null -> Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = colors.error)
            TextButton(onClick = onLoadMore) { Text("Повторить") }
        }

        else -> Box(Modifier.fillMaxWidth().height(24.dp))
    }
}

@Composable
private fun CommentLikeChip(
    liked: Boolean,
    count: Int,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val iconSize = if (compact) 13.dp else 15.dp
    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier,
        shape = CircleShape,
        color = if (liked) colors.primaryContainer else colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                LoadingIndicator(
                    modifier = Modifier.size(iconSize),
                    color = if (liked) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            } else {
                Icon(
                    imageVector = if (liked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = if (liked) "Убрать лайк" else "Поставить лайк",
                    tint = if (liked) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCount(count.toLong()),
                style = if (compact) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = if (liked) colors.onPrimaryContainer else colors.onSurfaceVariant,
                fontWeight = if (liked) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun CommentCard(
    comment: RobotComment,
    currentUserId: Long,
    deletingIds: Set<Long>,
    likingIds: Set<Long>,
    translatingIds: Set<Long>,
    onToggleLike: (commentId: Long, rootCommentId: Long) -> Unit,
    onTranslate: (Long) -> Unit,
    expanded: Boolean,
    replies: List<RobotComment>?,
    repliesLoadingMore: Boolean,
    repliesHasMore: Boolean,
    repliesError: String?,
    onToggleReplies: () -> Unit,
    onLoadMoreReplies: () -> Unit,
    onRetryReplies: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onReply: () -> Unit,
    onReplyToReply: (RobotComment) -> Unit,
    onDelete: () -> Unit,
    onDeleteReply: (RobotComment) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isOwn = currentUserId > 0L && comment.user_id == currentUserId
    val authorId = if (comment.user_id > 0L) comment.user_id else comment.userInfo?.user_id ?: 0L
    val deleting = comment.id in deletingIds
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = authorId > 0L) { onOpenProfile(authorId) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    url = comment.authorAvatar,
                    size = 34.dp,
                    fallbackIcon = Icons.Rounded.Person,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val date = commentDateText(comment)
                    if (date.isNotBlank()) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            CommentTextBlock(
                comment = comment,
                translating = comment.id in translatingIds,
                onTranslate = { onTranslate(comment.id) },
                compact = false,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CommentLikeChip(
                    liked = comment.is_upvote > 0,
                    count = comment.upvote_count,
                    enabled = comment.id > 0L,
                    loading = comment.id in likingIds,
                    onClick = { onToggleLike(comment.id, 0L) },
                )
                if (comment.p_count > 0) {
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        onClick = onToggleReplies,
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        ) {
                            Text(
                                text = if (expanded) "Скрыть ответы"
                                else "Ответы (${formatCount(comment.p_count.toLong())})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onReply,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(
                        Icons.Rounded.Reply,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Ответить", style = MaterialTheme.typography.labelMedium)
                }
                if (isOwn && comment.id > 0L) {
                    Spacer(Modifier.width(2.dp))
                    IconButton(
                        onClick = onDelete,
                        enabled = !deleting,
                        modifier = Modifier.size(32.dp),
                    ) {
                        if (deleting) {
                            LoadingIndicator(modifier = Modifier.size(15.dp), color = colors.error)
                        } else {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Удалить комментарий",
                                tint = colors.error,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        replies == null && repliesError != null -> Column {
                            Text(
                                text = repliesError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                            )
                            TextButton(
                                onClick = onRetryReplies,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.height(34.dp),
                            ) { Text("Повторить") }
                        }

                        replies == null -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            LoadingIndicator(modifier = Modifier.size(16.dp), color = colors.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Загружаю ответы…",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }

                        replies.isEmpty() -> Text(
                            text = "Ответов пока нет.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )

                        else -> {
                            replies.forEach { reply ->
                                ReplyCard(
                                    reply = reply,
                                    isOwn = currentUserId > 0L && reply.user_id == currentUserId,
                                    deleting = reply.id in deletingIds,
                                    liking = reply.id in likingIds,
                                    translating = reply.id in translatingIds,
                                    onToggleLike = { onToggleLike(reply.id, comment.id) },
                                    onTranslate = { onTranslate(reply.id) },
                                    onOpenProfile = onOpenProfile,
                                    onReply = { onReplyToReply(reply) },
                                    onDelete = { onDeleteReply(reply) },
                                )
                            }
                            when {
                                repliesLoadingMore -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 2.dp),
                                ) {
                                    LoadingIndicator(modifier = Modifier.size(15.dp), color = colors.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Загружаю ещё ответы…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }

                                repliesError != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = repliesError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = onRetryReplies,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp),
                                    ) { Text("Повторить") }
                                }

                                repliesHasMore -> TextButton(
                                    onClick = onLoadMoreReplies,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp),
                                ) { Text("Показать ещё ответы") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyCard(
    reply: RobotComment,
    isOwn: Boolean,
    deleting: Boolean,
    liking: Boolean,
    translating: Boolean,
    onToggleLike: () -> Unit,
    onTranslate: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val replyTargetName = reply.replyTargetName
    val authorId = if (reply.user_id > 0L) reply.user_id else reply.userInfo?.user_id ?: 0L
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = authorId > 0L) { onOpenProfile(authorId) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(
                        url = reply.authorAvatar,
                        size = 26.dp,
                        fallbackIcon = Icons.Rounded.Person,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = reply.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                val date = commentDateText(reply)
                if (date.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (reply.at_user_id > 0L && replyTargetName.isNotBlank()) {
                Text(
                    text = "В ответ: $replyTargetName",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                )
                Spacer(Modifier.height(3.dp))
            }
            CommentTextBlock(
                comment = reply,
                translating = translating,
                onTranslate = onTranslate,
                compact = true,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CommentLikeChip(
                    liked = reply.is_upvote > 0,
                    count = reply.upvote_count,
                    enabled = reply.id > 0L,
                    loading = liking,
                    onClick = onToggleLike,
                    compact = true,
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onReply,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp),
                ) {
                    Icon(
                        Icons.Rounded.Reply,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Ответить", style = MaterialTheme.typography.labelSmall)
                }
                if (isOwn && reply.id > 0L) {
                    Spacer(Modifier.width(2.dp))
                    IconButton(
                        onClick = onDelete,
                        enabled = !deleting,
                        modifier = Modifier.size(30.dp),
                    ) {
                        if (deleting) {
                            LoadingIndicator(modifier = Modifier.size(14.dp), color = colors.error)
                        } else {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Удалить ответ",
                                tint = colors.error,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun commentDateText(comment: RobotComment): String {
    val epoch = comment.createdTimeSeconds
    if (epoch > 0L) return formatShortDateTime(epoch)
    return comment.created_at.trim()
}

@Composable
private fun CommentTextBlock(
    comment: RobotComment,
    translating: Boolean,
    onTranslate: () -> Unit,
    compact: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    var showOriginal by rememberSaveable(comment.id) { mutableStateOf(false) }
    val translated = comment.isTranslated
    val shownText = if (translated && showOriginal) comment.content else comment.displayText
    val hasServerTranslation = !comment.tr_content.isNullOrBlank()
    val language = comment.language.trim()
    val canOfferTranslation = !hasServerTranslation && comment.id > 0L &&
        comment.content.isNotBlank() && !language.equals("ru", ignoreCase = true)
    Text(
        text = shownText.trim(),
        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
        color = colors.onSurface,
    )
    when {
        translated -> Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = translatedLabel(comment.language),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { showOriginal = !showOriginal },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(if (compact) 28.dp else 32.dp),
            ) {
                Text(
                    text = if (showOriginal) "Показать перевод" else "Показать оригинал",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        canOfferTranslation -> Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (translating) {
                LoadingIndicator(
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp),
                    color = colors.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Перевожу…",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                TextButton(
                    onClick = onTranslate,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    modifier = Modifier.height(if (compact) 28.dp else 32.dp),
                ) {
                    Icon(
                        Icons.Rounded.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 13.dp else 15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Перевести", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun translatedLabel(language: String): String {
    val code = language.trim().uppercase()
    return if (code.isBlank()) "Переведено" else "Переведено с $code"
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class RobotStat(
    val icon: ImageVector,
    val value: String,
    val label: String,
    val isLike: Boolean = false,
)

@Composable
private fun StatPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    active: Boolean = false,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val container = if (active) colors.primaryContainer else colors.surfaceContainerLow
    val iconTint = if (active) colors.onPrimaryContainer else colors.primary
    val labelColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (active) colors.onPrimaryContainer else colors.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            color = container,
        ) { content() }
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            color = container,
        ) { content() }
    }
}
