package com.m3waifu.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

@Serializable
data class UserProfile(
    val user_id: Long = 0,
    val token: String = "",
    val sn: String = "",
    val name: String = "",
    val avatar: String = "",
    val vip: Boolean = false,
    val ad_free: Boolean = false,
    val ad_free_expire: JsonElement? = null,
    val email: String = "",
    val login_type: String = "",
    val is_bind_email: Boolean = false,
    val is_set_password: Boolean = false,
    val coin: Int = 0,
    val star_coin: Int = 0,
    val reg_time: Long = 0,
    val login_time: Long = 0,
    val invite_code: String = "",
    val invite_url: String = "",
    val invite_num: Int = 0,
    val gender: Int = 0,
    val nsfw: Int = 0,
    val vip_type: JsonElement? = null,
    val can_create: Int = 0,
    val is_allow_voice: Boolean = true,
    val lang_code: String = "en",
    val author_note: String = "",
    val channel_id: Int = 0,
    val is_translate: Int = 0,
    val is_robot_translation: Int = 0,
    val character_translation: JsonElement? = null,
)

@Serializable
data class CategoryRef(
    val name: String = "",
    val cid: Int = 0,
    val category_id: Int = 0,
) {
    val id: Int get() = if (cid != 0) cid else category_id
}

@Serializable
data class TagRef(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class RobotCard(
    val robots_id: Long = 0,
    val robot_name: String = "",
    val avatar: String = "",
    val scene: String = "",
    val categories: JsonElement? = null,
    val chat_num: Long = 0,
    val message_num: Long = 0,
    val user_id: Long = 0,
    val user_name: String = "",
    val username: String = "",
    val greeting: String = "",
    val upvote_count: Int = 0,
    val category_list: List<CategoryRef> = emptyList(),
    val nsfw: Int = 0,
    val image_nsfw: Int = 0,
    val is_background_image: Int = 0,
    val background_image: String? = null,
    val default_language: String = "",
    val robot_description: String = "",
    val collect_count: Int = 0,
    val is_collect: Int = 0,
    val definition_visibility: Int = 0,
    val status: Int = 1,
    val audit_status: Int = 0,
    val visibility: Int = 1,
    val created_at: String = "",
) {
    val authorName: String get() = user_name.ifBlank { username }
    val categoryNames: List<String>
        get() = category_list.map { it.name }.filter { it.isNotBlank() && !it.equals("all", true) }
            .ifEmpty {
                // The `categories` field comes either as a comma-separated string or as an array.
                when (val c = categories) {
                    is JsonPrimitive -> c.contentOrNull.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    is kotlinx.serialization.json.JsonArray -> c.mapNotNull { el ->
                        when (el) {
                            is JsonPrimitive -> el.contentOrNull
                            is JsonObject -> (el["name"] as? JsonPrimitive)?.contentOrNull
                            else -> null
                        }
                    }.filter { it.isNotBlank() && !it.equals("all", true) }
                    else -> emptyList()
                }
            }
}

/**
 * One server-composed block of the main feed (`/client/common/home/app-home`).
 * Banners, activity promos and rankings keep their payload in the nested [node] item.
 */
@Serializable
data class HomeSection(
    val id: Long = 0,
    val type: String = "",
    val content: HomeSectionContent? = null,
    val platform: Int = 0,
    val upvote_count: Int = 0,
    val node: List<HomeSection> = emptyList(),
) {
    val resolvedContent: HomeSectionContent?
        get() = content ?: node.firstNotNullOfOrNull { it.content }

    val robots: List<RobotCard> get() = resolvedContent?.robots.orEmpty()

    val displayTitle: String
        get() = resolvedContent?.let { c -> c.title.ifBlank { c.in_title } }.orEmpty()
}

/** Payload of a [HomeSection]: either a robot collection or a promo/banner card. */
@Serializable
data class HomeSectionContent(
    val id: Long = 0,
    val type: Int = 0,
    val title: String = "",
    val description: String = "",
    val direction: Int = 0,
    val robots: List<RobotCard> = emptyList(),
    val image: String = "",
    val link: String = "",
    val in_title: String = "",
    val in_content: String = "",
    val in_top_image: String = "",
)

@Serializable
data class RobotAttribute(
    val key: String = "",
    @SerialName("val") val value: String = "",
)

/**
 * Snapshot of a character's fields in one of its "other" languages. The server keeps it in the
 * `other_lang` field as a JSON map `{ "<lang>": { "robot_name": ..., "greeting": ..., ... } }`.
 */
@Serializable
data class OtherLangVersion(
    val lang: String = "",
    val robot_name: String = "",
    val scene: String = "",
    val robot_description: String = "",
    val greeting: String = "",
    val conversations: String = "",
    val guide_for_use: String = "",
    val attributes: List<RobotAttribute> = emptyList(),
) {
    val hasContent: Boolean
        get() = robot_name.isNotBlank() || scene.isNotBlank() || robot_description.isNotBlank() ||
            greeting.isNotBlank() || conversations.isNotBlank() || guide_for_use.isNotBlank() ||
            attributes.any { it.key.isNotBlank() || it.value.isNotBlank() }
}

/** Public author info attached to a robot comment (`userInfo`). */
@Serializable
data class CommentUser(
    val user_id: Long = 0,
    val name: String = "",
    val avatar: String = "",
)

/**
 * A user's comment on a robot (or a reply to another comment), as returned by
 * `/client/robot/comments` and `/client/robot/comment/reply-list`.
 */
@Serializable
data class RobotComment(
    val id: Long = 0,
    val user_id: Long = 0,
    val content: String = "",
    val tr_content: String? = null,
    val language: String = "",
    val upvote_count: Int = 0,
    val p_count: Int = 0,
    val pid: Long = 0,
    val is_upvote: Int = 0,
    val created_at: String = "",
    val created_time: JsonElement? = null,
    val reply_to: Long = 0,
    val at_user_id: Long = 0,
    val userInfo: CommentUser? = null,
    val at_user_info: CommentUser? = null,
) {
    val authorName: String get() = userInfo?.name?.trim().orEmpty().ifBlank { "Пользователь" }
    val authorAvatar: String get() = userInfo?.avatar.orEmpty()

    /** Name of the user this reply points at, when the server included it. */
    val replyTargetName: String get() = at_user_info?.name?.trim().orEmpty()

    /** The server translates comments into the request language and puts the result in `tr_content`. */
    val displayText: String get() = tr_content?.takeIf { it.isNotBlank() } ?: content
    val isTranslated: Boolean get() = !tr_content.isNullOrBlank() && tr_content != content
    val createdTimeSeconds: Long get() = created_time.asLong() ?: 0L
}

/** Authoritative like state returned by `/client/robot/comment-upvote`. */
data class CommentLikeState(
    val liked: Boolean,
    val count: Int,
)

@Serializable
data class SceneImage(
    val id: Long = 0,
    val image_url: String = "",
    val trigger: String = "",
    val trigger_desc: String = "",
    val template: String = "",
    val template_code: String = "",
    val name: String = "",
    val emotion: String = "",
) {
    val triggerText: String get() = trigger_desc.ifBlank { trigger }.ifBlank { name }
}

@Serializable
data class LorebookCreator(
    val user_id: Long = 0,
    val name: String = "",
    val avatar: String = "",
)

@Serializable
data class LorebookItem(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val cover: String = "",
    val cover_thumb: String = "",
    val visibility: Int = 0,
    val entry_count: Int = 0,
    val status: Int = 1,
    val has_live: Int = 0,
    val is_draft: Int = 0,
    val pub_status: Int = 0,
    val is_owner: Int = 0,
    val bound_current_robot: JsonElement? = null,
    val can_collect: Int = 0,
    val can_share: Int = 0,
    val citation_num: Int = 0,
    val is_collected: Int = 0,
    val creator: LorebookCreator? = null,
    val created_at: JsonElement? = null,
    val updated_at: JsonElement? = null,
)

@Serializable
data class LorebookEntry(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val keywords: List<String> = emptyList(),
    val sort: Int = 0,
)

@Serializable
data class LorebookDetail(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val cover: String = "",
    val visibility: Int = 0,
    val entry_count: Int = 0,
    val is_owner: Int = 0,
    val is_draft: Int = 0,
    val entries: List<LorebookEntry> = emptyList(),
    val robots: JsonElement? = null,
)

@Serializable
data class RobotDetail(
    val user_id: Long = 0,
    val robots_id: Long = 0,
    val robot_name: String = "",
    val avatar: String = "",
    val scene: String = "",
    val categories: List<CategoryRef> = emptyList(),
    val robot_description: String = "",
    val greeting: String = "",
    val chat_num: Long = 0,
    val message_num: Long = 0,
    val upvote_count: Int = 0,
    val comment_count: Int = 0,
    val collect_count: Int = 0,
    val is_collect: Int = 0,
    val is_upvote: Int = 0,
    val user_name: String = "",
    val user_avatar: String = "",
    val background_image: String? = null,
    val tags: List<TagRef> = emptyList(),
    val voice_id: JsonElement? = null,
    val voice_name: String = "",
    val voice_url: String = "",
    val voice_len: JsonElement? = null,
    val nsfw: Int = 0,
    val default_language: String = "",
    val other_lang: String = "",
    val other_lang_versions: List<OtherLangVersion> = emptyList(),
    val created_at: String = "",
    val featured: JsonElement? = null,
    val visibility: Int = 1,
    val definition_visibility: Int = 0,
    val gender: Int = 3,
    val attributes: List<RobotAttribute> = emptyList(),
    val conversations: String = "",
    val guide_for_use: String = "",
    val guide_use_state: Int = 0,
    val background_music_id: Int? = null,
    val creator_bg_music: JsonElement? = null,
    val lorebooks: List<LorebookItem> = emptyList(),
    val scene_images: List<SceneImage> = emptyList(),
    val pre_fields: JsonElement? = null,
    val is_ai: Int = 0,
    val status: Int = 1,
    val audit_status: Int = 0,
    val source_robots_id: JsonElement? = null,
    val share_count: Int = 0,
) {
    fun voiceIdInt(): Int = when (voice_id) {
        is JsonPrimitive -> voice_id.content.toIntOrNull() ?: 0
        else -> 0
    }

    /** Prompt / example dialogue is exposed by the server only for own robots or when the author allows it. */
    val promptAllowed: Boolean get() = conversations.isNotBlank()

    /** Display name of the background music track, when the server included it. */
    val musicTitle: String
        get() = (creator_bg_music as? JsonObject)?.get("song_name").asString().orEmpty()
}

/**
 * Editable copy of a robot used by the create/edit/clone screen. Built from the public detail
 * endpoint (plus the legacy detail one for own robots).
 */
data class RobotEditSource(
    val robotId: Long? = null,
    val name: String = "",
    val avatar: String = "",
    val gender: Int = 3,
    val greeting: String = "",
    val scene: String = "",
    val description: String = "",
    val conversations: String = "",
    val attributes: List<RobotAttribute> = emptyList(),
    val categoryIds: List<Int> = emptyList(),
    val tags: List<String> = emptyList(),
    val visibility: Int = 1,
    val definitionVisibility: Int = 1,
    val guideForUse: String = "",
    val guideUseState: Int = 0,
    val voiceId: Int = 0,
    val backgroundMusicId: Int? = null,
    val lorebookIds: List<Long> = emptyList(),
    val sceneImages: List<SceneImage> = emptyList(),
    val backgroundImage: String? = null,
)

@Serializable
data class RobotBrief(
    val robots_id: Long = 0,
    val robot_name: String = "",
    val avatar: String = "",
    val default_language: String = "",
    val nsfw: Int = 0,
    val visibility: Int = 0,
    val user_id: Long = 0,
    val user_name: String = "",
    val user_avatar: String = "",
    val scene: String = "",
    val robot_description: String = "",
    val greeting: String = "",
    val tags: List<TagRef> = emptyList(),
    val upvote_count: Int = 0,
    val chat_num: Long = 0,
)

@Serializable
data class ChatRobot(
    val robot_info: RobotBrief = RobotBrief(),
)

@Serializable
data class ModelInfo(
    val name: String = "",
    val model_id: Int = 0,
    val only_vip: Int = 0,
    val intro: String = "",
    val coins: Int = 0,
    val billing_asset: Int = 0,
    val billing_mode: Int = 0,
    val vip_free: Int = 0,
) {
    /** A model is free when it costs neither coins/energy nor requires VIP. */
    val isFree: Boolean get() = coins == 0 && only_vip == 0
}

@Serializable
data class SessionInfo(
    val id: Long = 0,
    val chat_id: String = "",
    val name: String = "",
    val session_name: String = "",
    val type: Int = 0,
    val user_id: Long = 0,
    val dst_id: Long = 0,
    val pinned: Int = 0,
    val unread_count: Int = 0,
    val last_time: Long = 0,
    val in_effect: Int = 1,
    val created_at: String = "",
    val updated_at: String = "",
    val model_id: Int = 0,
    val model_name: String = "",
    val language_model: String = "",
    val model_info: ModelInfo? = null,
    val chat_robot: ChatRobot? = null,
    val session_update_time: Long = 0,
    val user_character_id: Long = 0,
    val user_character_name: String = "",
    val user_character_avatar: String = "",
    val lorebook_enabled: JsonElement? = null,
    val creator_lorebook: JsonElement? = null,
    val mine_lorebook: JsonElement? = null,
    val scene_images_open: JsonElement? = null,
)

@Serializable
data class ChatMessage(
    val id: Long = 0,
    val uuid: String = "",
    val session_id: Long = 0,
    val chat_id: String = "",
    val type: Int = 0,
    val src_id: Long = 0,
    val content_type: Int = 1,
    val content: String = "",
    val lang_code: String = "",
    val translate_content: String = "",
    val image_url: JsonElement? = null,
    val extra: JsonElement? = null,
    val send_time: JsonElement? = null,
    val created_at: JsonElement? = null,
    val updated_at: JsonElement? = null,
    val server_timestamp: JsonElement? = null,
    val send_timestamp: JsonElement? = null,
    val tag: Long = 0,
    val has_sensitive: Boolean = false,
    val user_id: JsonElement? = null,
    val robot_id: JsonElement? = null,
    val at_type: JsonElement? = null,
    val at_ids: JsonElement? = null,
    val command: String? = null,
) {
    val isFromUser: Boolean get() = type == 2
    fun imageUrl(): String? = image_url.asString()?.takeIf { it.isNotBlank() }
}

@Serializable
data class SessionListItem(
    val id: Long = 0,
    val chat_id: String = "",
    val session_name: String = "",
    val name: String = "",
    val type: Int = 0,
    val pinned: Int = 0,
    val unread_count: Int = 0,
    val last_time: Long = 0,
    val dst_id: Long = 0,
    val chat_robot: ChatRobot? = null,
    val chat_record: List<ChatMessage> = emptyList(),
) {
    val displayName: String get() = session_name.ifBlank { name }
}

@Serializable
data class HistoryData(
    val tag: Long = 0,
    val bound_time: Long = 0,
    val chat_record: List<ChatMessage> = emptyList(),
    val has_more: Boolean = false,
)

@Serializable
data class SingleSession(
    val session_id: Long = 0,
    val chat_id: String = "",
    val robot_id: Long = 0,
    val session_update_time: Long = 0,
)

@Serializable
data class CoinBalance(
    val energy_coin: Int = 0,
    val start_coin: Int = 0,
)

@Serializable
data class CaptchaData(
    val key: String = "",
    val base64: String = "",
)

@Serializable
data class AdapterLoginData(
    val token: String = "",
    val uid: Long = 0,
    val sn: String = "",
)

@Serializable
data class SendResult(
    val id: Long = 0,
    val tag: Long = 0,
    val messages: Map<String, String> = emptyMap(),
)

@Serializable
data class SearchData(
    val data: List<RobotCard> = emptyList(),
    val is_nsfw_tip: Boolean = false,
)

@Serializable
data class UserCharacter(
    val character_id: Long = 0,
    val user_id: Long = 0,
    val gender: JsonElement? = null,
    val character_name: String = "",
    val character_avatar: String = "",
    val character_description: String = "",
    val translate: JsonElement? = null,
    val is_default: Int = 0,
    val create_time: String = "",
)

@Serializable
data class UploadTicket(
    val method: String = "PUT",
    val upload_url: String = "",
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
    val expires_in: Int = 600,
)

@Serializable
data class MusicGroup(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class MusicTrack(
    val id: Int = 0,
    val song_name: String = "",
    val url: String = "",
    val backgroup_type_id: Int = 0,
    val group: MusicGroup? = null,
)

@Serializable
data class VoiceItem(
    val vo_id: Long = 0,
    val vo_name: String = "",
    val vo_url: String = "",
    val vo_times: Int = 0,
    val tags: List<String> = emptyList(),
    val upload_id: Long = 0,
)

@Serializable
data class SceneTemplate(
    val id: Long = 0,
    val code: String = "",
    val name: String = "",
    val default_trigger: String = "",
    val sort: Int = 0,
)

@Serializable
data class CategoryOption(
    val id: Int,
    val name: String,
)

/** Category tab in the home feed (`/Api/Categories/index`). */
@Serializable
data class HomeCategory(
    val cid: Int = 0,
    val name: String = "",
    val sequence: Int = 0,
)

/** Public profile info returned by `/Api/Follower/userInformation`. */
@Serializable
data class UserProfileInfo(
    val user_id: Long = 0,
    val username: String = "",
    val avatar: String = "",
    val author_note: String = "",
    val follow_num: Int = 0,
    val fans_num: Int = 0,
    val robot_num: Int = 0,
    val story_num: Int = 0,
    val like_num: Int = 0,
    val is_follow: JsonElement? = null,
    val is_show_follows: JsonElement? = null,
    val is_show_fans: JsonElement? = null,
    val is_hiwaifu: JsonElement? = null,
    val block_state: JsonElement? = null,
) {
    val followed: Boolean get() = is_follow.asFlag(false)
    val showsFollows: Boolean get() = is_show_follows.asFlag(true)
    val showsFans: Boolean get() = is_show_fans.asFlag(true)
    val blocked: Boolean get() = block_state.asFlag(false)
}

private fun JsonElement?.asFlag(default: Boolean): Boolean {
    val p = this as? JsonPrimitive ?: return default
    if (p === JsonNull) return default
    if (p.isString) {
        val s = p.content.trim()
        return when (s.lowercase()) {
            "1", "true", "yes" -> true
            "0", "false", "no", "" -> false
            else -> default
        }
    }
    return p.booleanOrNull ?: p.contentOrNull?.toIntOrNull()?.let { it != 0 } ?: default
}

/** Counters for the logged-in account returned by `/Api/Follower/count`. */
@Serializable
data class FollowerCount(
    val follower_count: Int = 0,
    val attention_count: Int = 0,
    val block_count: Int = 0,
    val robot_comment_count: Int = 0,
    val collect_count: Int = 0,
    val robot_count: Int = 0,
    val story_book_count: Int = 0,
)

/** One row of a followers/following list (`/Api/Follower/attentions|followers`). */
@Serializable
data class FollowUser(
    val user_id: Long = 0,
    val name: String = "",
    val avatar: String = "",
    val gender: Int = 0,
    val id: Long = 0,
    val author_note: String? = null,
)

/** Cursor-paginated followers/following list. */
data class FollowListPage(
    val items: List<FollowUser>,
    val nextCursor: Long?,
    val hasMore: Boolean,
)

/** Robot attached to a comment in the current user's comments list. */
@Serializable
data class UserCommentRobot(
    val robot_name: String = "",
    val avatar: String = "",
)

/** A comment written by the current user, as returned by `/client/robot/user-comments`. */
@Serializable
data class UserCommentItem(
    val id: Long = 0,
    val robot_id: Long = 0,
    val content: String = "",
    val status: Int = 1,
    val robot: UserCommentRobot? = null,
)

/** Result of a paginated list request. */
data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val hasMore: Boolean,
    val total: Int = 0,
)

/** Payload used to create or update a robot via legacy /Api/v1.0/Robots/create|update. */
data class RobotPayload(
    val robotsId: Long? = null,
    val robotName: String,
    val avatar: String,
    val gender: Int,
    val greeting: String,
    val scene: String,
    val robotDescription: String,
    val conversations: String,
    val attributes: List<RobotAttribute>,
    val categories: List<Int>,
    val tags: List<String>,
    val visibility: Int,
    val definitionVisibility: Int,
    val guideForUse: String,
    val guideUseState: Int,
    val voiceId: Int,
    val backgroundMusicId: Int?,
    val lorebookIds: List<Long>,
    val sceneImages: List<SceneImage>,
    val backgroundImage: String? = null,
)
