package com.m3waifu.app.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.m3waifu.app.data.RobotCard
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- markup

/**
 * Minimal Markdown-ish renderer for roleplay text:
 * - `*actions*` are shown italic and in [actionColor] (muted/darker than regular text);
 * - text in double quotes (`"…"`, `“…”`, `«…»`, `„…“`) is bold — this is spoken dialogue;
 * - `**bold**` is kept for explicit markdown bold.
 * Unmatched markers simply toggle the style for the rest of the string.
 */
fun parseMarkup(text: String, actionColor: Color = Color.Unspecified): AnnotatedString = buildAnnotatedString {
    var i = 0
    var segStart = 0
    var markdownBold = false
    var action = false
    var speech = false

    fun isQuote(c: Char): Boolean =
        c == '"' || c == '“' || c == '”' || c == '«' || c == '»' || c == '„'

    fun flush(end: Int) {
        if (end <= segStart) return
        val chunk = text.substring(segStart, end)
        val bold = markdownBold || speech
        if (!bold && !action) {
            append(chunk)
        } else {
            val style = SpanStyle(
                fontWeight = if (bold) FontWeight.Bold else null,
                fontStyle = if (action) FontStyle.Italic else null,
                color = if (action && actionColor != Color.Unspecified) actionColor else Color.Unspecified,
            )
            withStyle(style) { append(chunk) }
        }
    }

    while (i < text.length) {
        if (text.startsWith("**", i)) {
            flush(i)
            i += 2
            markdownBold = !markdownBold
            segStart = i
        } else if (text[i] == '*') {
            flush(i)
            i += 1
            action = !action
            segStart = i
        } else if (isQuote(text[i])) {
            flush(i)
            segStart = i
            i += 1
            if (speech) {
                // Closing quote stays bold together with the spoken phrase.
                flush(i)
                segStart = i
                speech = false
            } else {
                // Opening quote is bold too.
                speech = true
                flush(i)
                segStart = i
            }
        } else {
            i++
        }
    }
    flush(text.length)
}

@Composable
fun MarkupText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = Int.MAX_VALUE,
) {
    val baseColor = if (color != Color.Unspecified) color else LocalContentColor.current
    // Much darker / more muted than the regular bubble text (works in dark and light themes).
    val actionColor = baseColor.copy(alpha = 0.5f)
    val annotated = remember(text, actionColor) { parseMarkup(text, actionColor) }
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private val starsRegex = Regex("\\*+")
private val spacesRegex = Regex("\\s+")

/** Plain one-line preview of a message (markers stripped, whitespace collapsed). */
fun plainPreview(text: String): String = text.replace(starsRegex, "").replace(spacesRegex, " ").trim()

// ---------------------------------------------------------------- formatting

fun formatCount(n: Long): String = when {
    n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 10_000L -> String.format(Locale.US, "%.0fK", n / 1000.0)
    n >= 1000L -> String.format(Locale.US, "%.1fK", n / 1000.0)
    else -> n.toString()
}

fun formatShortDateTime(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val d = Date(epochSeconds * 1000L)
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = d }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(d)
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) ->
            SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(d)

        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(d)
    }
}

fun formatClock(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

/**
 * Message timestamps come either as epoch seconds (numbers, websocket events) or as
 * "yyyy-MM-dd HH:mm:ss" strings (history endpoint). Returns epoch seconds or null.
 */
fun parseSendTime(el: JsonElement?): Long? {
    val p = el as? JsonPrimitive ?: return null
    val c = p.contentOrNull ?: return null
    c.toLongOrNull()?.let { return it }
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        sdf.parse(c)?.time?.let { it / 1000L }
    }.getOrNull()
}

// ---------------------------------------------------------------- small building blocks

@Composable
fun Avatar(
    url: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Rounded.SmartToy,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(size * 0.55f),
                )
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator()
    }
}

@Composable
fun MessageState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    primaryAction: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            if (primaryAction) {
                Button(onClick = onAction) { Text(actionText) }
            } else {
                FilledTonalButton(onClick = onAction) { Text(actionText) }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- cards

/** Vertical poster card used in home grids. */
@Composable
fun RobotCardItem(card: RobotCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(0.74f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.22f to Color.Transparent,
                            1f to Color(0xEE0E0A18),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
            ) {
                Text(
                    text = card.robot_name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val scenePreview = remember(card.scene) { plainPreview(card.scene) }
                if (scenePreview.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = scenePreview,
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardStat(Icons.Rounded.ChatBubble, formatCount(card.chat_num))
                    Spacer(Modifier.width(8.dp))
                    CardStat(Icons.Rounded.Favorite, formatCount(card.upvote_count.toLong()))
                    Spacer(Modifier.width(8.dp))
                    CardStat(Icons.Rounded.Sms, formatCount(card.message_num))
                }
                card.categoryNames.firstOrNull()?.let { name ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = name,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Small icon + number pair shown on cards (on top of artwork). */
@Composable
private fun CardStat(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

/** Wide horizontal card used in the featured carousel on the home tab. */
@Composable
fun FeaturedRobotCard(card: RobotCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.width(270.dp).aspectRatio(1.45f),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (card.avatar.isNotBlank()) {
                AsyncImage(
                    model = card.avatar,
                    contentDescription = card.robot_name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.35f to Color.Transparent,
                            1f to Color(0xE60E0A18),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
            ) {
                Text(
                    text = card.robot_name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val featuredScene = remember(card.scene) { plainPreview(card.scene) }
                if (featuredScene.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = featuredScene,
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardStat(Icons.Rounded.ChatBubble, formatCount(card.chat_num))
                    Spacer(Modifier.width(8.dp))
                    CardStat(Icons.Rounded.Favorite, formatCount(card.upvote_count.toLong()))
                    Spacer(Modifier.width(8.dp))
                    CardStat(Icons.Rounded.Sms, formatCount(card.message_num))
                }
            }
        }
    }
}

/** Horizontal row card used in search results. */
@Composable
fun RobotRowItem(card: RobotCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                if (card.avatar.isNotBlank()) {
                    AsyncImage(
                        model = card.avatar,
                        contentDescription = card.robot_name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp),
                    )
                } else {
                    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SmartToy, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.robot_name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.authorName.isNotBlank()) {
                    Text(
                        text = "@${card.authorName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (card.scene.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = plainPreview(card.scene),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tags = card.categoryNames
                    if (tags.isNotEmpty()) {
                        Text(
                            text = tags.take(2).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Icon(
                        Icons.Rounded.ChatBubble,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatCount(card.chat_num),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatCount(card.upvote_count.toLong()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatCount(card.message_num),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
