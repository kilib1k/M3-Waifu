package com.m3waifu.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Tolerant parser for the legacy `/Api/Robots/detail` response.
 *
 * Own robots get a noticeably richer payload than public ones (prompt, attributes, lorebooks,
 * scene moments, voice/music info, ...), and some of these fields come back with slightly
 * different types depending on how the robot was created or edited. A strict kotlinx.serialization
 * decode fails the whole page over a single mismatched field, so every field is read defensively
 * here and unknown/unexpected values fall back to the model defaults.
 */
internal object RobotDetailParser {

    fun parse(raw: JsonElement?, json: Json): RobotDetail? {
        val el = unwrap(raw, json) ?: return null
        val o = el as? JsonObject ?: return null
        return RobotDetail(
            user_id = o.lng("user_id"),
            robots_id = o.lng("robots_id").let { if (it > 0L) it else o.lng("robot_id") },
            robot_name = o.str("robot_name"),
            avatar = o.str("avatar"),
            scene = o.str("scene"),
            categories = o.categories(json),
            robot_description = o.str("robot_description"),
            greeting = o.str("greeting"),
            chat_num = o.lng("chat_num"),
            message_num = o.lng("message_num"),
            upvote_count = o.int("upvote_count"),
            comment_count = o.int("comment_count"),
            collect_count = o.int("collect_count"),
            is_collect = o.int("is_collect"),
            is_upvote = userUpvoted(o, json),
            user_name = o.str("user_name"),
            user_avatar = o.str("user_avatar"),
            background_image = o.strOrNull("background_image"),
            tags = o.tags(json),
            voice_id = o.elem("voice_id"),
            voice_name = o.str("voice_name"),
            voice_url = o.str("voice_url"),
            voice_len = o.elem("voice_len"),
            nsfw = o.int("nsfw"),
            default_language = o.str("default_language"),
            other_lang = o.str("other_lang"),
            other_lang_versions = o.otherLangVersions(json),
            created_at = o.str("created_at"),
            featured = o.elem("featured"),
            visibility = o.int("visibility", 1),
            definition_visibility = o.int("definition_visibility"),
            gender = o.int("gender", 3).let { if (it in 1..3) it else 3 },
            attributes = o.attributes(),
            conversations = o.str("conversations"),
            guide_for_use = o.str("guide_for_use"),
            guide_use_state = o.int("guide_use_state"),
            background_music_id = o.longOrNull("background_music_id")?.toInt(),
            creator_bg_music = o.elem("creator_bg_music"),
            lorebooks = o.lorebooks(),
            scene_images = o.sceneImages(),
            pre_fields = o.elem("pre_fields"),
            is_ai = o.int("is_ai"),
            status = o.int("status", 1),
            audit_status = o.int("audit_status"),
            source_robots_id = o.elem("source_robots_id"),
            share_count = o.int("share_count"),
        )
    }

    /**
     * Current user's like state. The legacy detail payload always carries a feature flag in
     * top-level `is_upvote`, so the real per-user flag must come from `user_is_upvote` (or the
     * nested `user.upvote` shape used by newer responses).
     */
    private fun userUpvoted(o: JsonObject, json: Json): Int {
        if (o.raw("user_is_upvote") != null) return if (o.int("user_is_upvote") > 0) 1 else 0
        val user = obj(o.raw("user"), json)
        if (user != null && user.raw("upvote") != null) return if (user.int("upvote") > 0) 1 else 0
        return 0
    }

    /** Accepts an object, or a JSON string that itself contains an object. */
    private fun unwrap(raw: JsonElement?, json: Json): JsonElement? {
        if (raw == null || raw is JsonNull) return null
        if (raw is JsonObject) return raw
        if (raw is JsonArray) {
            // Some endpoints wrap the object in a single-element list.
            val first = raw.firstOrNull() ?: return null
            return unwrap(first, json)
        }
        val s = (raw as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.startsWith("{") || it.startsWith("[") }
            ?: return null
        return runCatching { unwrap(json.parseToJsonElement(s), json) }.getOrNull()
    }

    private fun JsonObject.raw(key: String): JsonElement? = get(key)?.takeIf { it !is JsonNull }

    private fun JsonObject.elem(key: String): JsonElement? = raw(key)

    private fun JsonObject.str(key: String, def: String = ""): String = strOrNull(key) ?: def

    private fun JsonObject.strOrNull(key: String): String? {
        val v = raw(key) ?: return null
        val p = v as? JsonPrimitive ?: return null
        return p.contentOrNull
    }

    private fun JsonObject.longOrNull(key: String): Long? {
        val v = raw(key) ?: return null
        val p = v as? JsonPrimitive ?: return null
        val s = p.contentOrNull?.trim() ?: return null
        return s.toLongOrNull() ?: s.toDoubleOrNull()?.toLong()
            ?: when (s.lowercase()) {
                "true" -> 1L
                "false" -> 0L
                else -> null
            }
    }

    private fun JsonObject.lng(key: String, def: Long = 0L): Long = longOrNull(key) ?: def

    private fun JsonObject.int(key: String, def: Int = 0): Int = (longOrNull(key) ?: def.toLong()).toInt()

    private fun JsonObject.arr(key: String, json: Json): List<JsonElement> {
        val v = raw(key) ?: return emptyList()
        return when (v) {
            is JsonArray -> v.toList()
            is JsonObject -> listOf(v)
            is JsonPrimitive -> {
                val s = v.contentOrNull?.trim().orEmpty()
                if (s.startsWith("[")) {
                    runCatching { (json.parseToJsonElement(s) as? JsonArray)?.toList() }.getOrNull().orEmpty()
                } else emptyList()
            }
        }
    }

    private fun obj(el: JsonElement?, json: Json): JsonObject? = unwrap(el, json) as? JsonObject

    private fun prim(el: JsonElement?, json: Json): JsonPrimitive? = when (el) {
        null, is JsonNull -> null
        is JsonPrimitive -> el
        is JsonArray -> el.firstOrNull()?.let { prim(it, json) }
        is JsonObject -> null
    }

    private fun JsonObject.categories(json: Json): List<CategoryRef> {
        val v = raw("categories")
        // Sometimes categories arrive as a single string like "OC, Romance".
        val single = (prim(v, json))?.takeIf { it.isString }?.contentOrNull
        if (single != null && !single.trim().startsWith("[")) {
            return single.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                .map { CategoryRef(name = it) }
        }
        return arr("categories", json).mapNotNull { item ->
            val o = obj(item, json)
            if (o != null) {
                val cid = o.int("cid").let { if (it != 0) it else o.int("category_id") }
                val cid2 = if (cid != 0) cid else o.int("id")
                CategoryRef(
                    name = o.str("name"),
                    cid = cid2,
                    category_id = o.int("category_id"),
                )
            } else {
                val s = prim(item, json)?.takeIf { it.isString }?.contentOrNull?.trim().orEmpty()
                if (s.isEmpty()) null else CategoryRef(name = s, cid = s.toIntOrNull() ?: 0)
            }
        }.filter { it.name.isNotBlank() || it.id != 0 }
    }

    private fun JsonObject.tags(json: Json): List<TagRef> {
        val v = raw("tags")
        val single = (prim(v, json))?.takeIf { it.isString }?.contentOrNull
        if (single != null && !single.trim().startsWith("[")) {
            return single.split(",").map { it.trim() }.filter { it.isNotEmpty() }.map { TagRef(name = it) }
        }
        return arr("tags", json).mapNotNull { item ->
            val o = obj(item, json)
            if (o != null) {
                val name = o.str("name").ifBlank { o.str("tag_name") }
                val id = o.int("id").let { if (it != 0) it else o.int("tag_id") }
                if (name.isBlank() && id == 0) null else TagRef(id = id, name = name)
            } else {
                val s = prim(item, json)?.takeIf { it.isString }?.contentOrNull?.trim().orEmpty()
                if (s.isEmpty()) null else TagRef(name = s)
            }
        }
    }

    private fun JsonObject.attributes(): List<RobotAttribute> = parseAttributes(arr("attributes", jsonForAttrs))

    private fun parseAttributes(items: List<JsonElement>): List<RobotAttribute> = items.mapNotNull { item ->
        val o = item as? JsonObject ?: return@mapNotNull null
        val key = o.str("key").ifBlank { o.str("name") }
        val value = o.str("val").ifBlank { o.str("value") }
        if (key.isBlank() && value.isBlank()) null else RobotAttribute(key = key, value = value)
    }

    /**
     * Parses `other_lang`: usually a JSON string with a map of language code to a snapshot of the
     * character fields (name, greeting, description, ...). Also tolerates an already-parsed JSON
     * object/array and an array of `{lang, ...}` objects; malformed values are ignored.
     */
    private fun JsonObject.otherLangVersions(json: Json): List<OtherLangVersion> {
        val raw = raw("other_lang") ?: return emptyList()
        val root: JsonElement = if (raw is JsonPrimitive) {
            val text = raw.contentOrNull?.trim().orEmpty()
            if (text.isEmpty() || text == "null") return emptyList()
            runCatching { json.parseToJsonElement(text) }.getOrNull() ?: return emptyList()
        } else {
            raw
        }
        val versions = when (root) {
            is JsonObject -> root.entries.mapNotNull { (lang, value) ->
                val o = value as? JsonObject ?: return@mapNotNull null
                parseOtherLangVersion(lang, o)
            }
            is JsonArray -> root.mapNotNull { item ->
                val o = item as? JsonObject ?: return@mapNotNull null
                val lang = o.str("lang").ifBlank { o.str("language") }
                    .ifBlank { o.str("code") }.ifBlank { o.str("key") }
                if (lang.isBlank()) null else parseOtherLangVersion(lang, o)
            }
            else -> emptyList()
        }
        return versions.filter { it.hasContent }
    }

    private fun parseOtherLangVersion(lang: String, o: JsonObject): OtherLangVersion {
        val attrItems: List<JsonElement> = when (val rawAttrs = o.raw("attributes")) {
            is JsonArray -> rawAttrs.toList()
            is JsonPrimitive -> {
                val s = rawAttrs.contentOrNull?.trim().orEmpty()
                if (s.startsWith("[")) {
                    runCatching { (jsonForAttrs.parseToJsonElement(s) as? JsonArray)?.toList() }
                        .getOrNull().orEmpty()
                } else emptyList()
            }
            else -> emptyList()
        }
        return OtherLangVersion(
            lang = lang.trim(),
            robot_name = o.str("robot_name").ifBlank { o.str("name") },
            scene = o.str("scene"),
            robot_description = o.str("robot_description").ifBlank { o.str("description") },
            greeting = o.str("greeting"),
            conversations = o.str("conversations"),
            guide_for_use = o.str("guide_for_use"),
            attributes = parseAttributes(attrItems),
        )
    }

    // A tiny Json instance only used to parse stringified arrays (never throws at init).
    private val jsonForAttrs = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun JsonObject.lorebooks(): List<LorebookItem> = arr("lorebooks", jsonForAttrs).mapNotNull { item ->
        val o = item as? JsonObject ?: return@mapNotNull null
        val creator = o["creator"] as? JsonObject
        val cid = o.lng("id").let { if (it > 0L) it else o.lng("lorebook_id") }
        if (cid == 0L && o.str("title").isBlank()) return@mapNotNull null
        LorebookItem(
            id = cid,
            title = o.str("title"),
            description = o.str("description"),
            cover = o.str("cover"),
            cover_thumb = o.str("cover_thumb"),
            visibility = o.int("visibility"),
            entry_count = o.int("entry_count"),
            status = o.int("status", 1),
            has_live = o.int("has_live"),
            is_draft = o.int("is_draft"),
            pub_status = o.int("pub_status"),
            is_owner = o.int("is_owner"),
            bound_current_robot = o.elem("bound_current_robot"),
            can_collect = o.int("can_collect"),
            can_share = o.int("can_share"),
            citation_num = o.int("citation_num"),
            is_collected = o.int("is_collected"),
            creator = creator?.let {
                LorebookCreator(
                    user_id = it.lng("user_id"),
                    name = it.str("name"),
                    avatar = it.str("avatar"),
                )
            },
            created_at = o.elem("created_at"),
            updated_at = o.elem("updated_at"),
        )
    }

    private fun JsonObject.sceneImages(): List<SceneImage> = arr("scene_images", jsonForAttrs).mapNotNull { item ->
        val o = item as? JsonObject ?: return@mapNotNull null
        SceneImage(
            id = o.lng("id").let { if (it > 0L) it else o.lng("scene_image_id") },
            image_url = o.str("image_url").ifBlank { o.str("url") },
            trigger = o.str("trigger"),
            trigger_desc = o.str("trigger_desc"),
            template = o.str("template"),
            template_code = o.str("template_code"),
            name = o.str("name"),
            emotion = o.str("emotion"),
        )
    }
}
