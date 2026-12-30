package com.m3waifu.app.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m3waifu.app.BuildConfig
import com.m3waifu.app.ui.AppViewModel
import com.m3waifu.app.ui.LANGUAGE_OPTIONS
import com.m3waifu.app.ui.components.SectionTitle
import com.m3waifu.app.ui.languageLabel

@Composable
fun SettingsScreen(appVm: AppViewModel) {
    val profile by appVm.profile.collectAsStateWithLifecycle()
    val darkMode by appVm.darkMode.collectAsStateWithLifecycle()
    val dynamicColor by appVm.dynamicColor.collectAsStateWithLifecycle()
    val langMode by appVm.langMode.collectAsStateWithLifecycle()
    val langCode by appVm.langCode.collectAsStateWithLifecycle()
    val message by appVm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmLogout by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
            appVm.consumeMessage()
        }
    }

    val systemLang = appVm.systemLang()
    val effectiveLang = if (langMode == 0) systemLang else langCode.ifBlank { systemLang }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(12.dp))

            // ---- language & translation
            SectionTitle("Язык и перевод", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Surface(
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Язык общения и перевода",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (langMode == 0) {
                                        "Как в системе · ${languageLabel(effectiveLang)}"
                                    } else {
                                        languageLabel(effectiveLang)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Персонажи отвечают на выбранном языке, а входящие сообщения автоматически переводятся на него. " +
                            "Режим «Как в системе» берёт язык устройства (сейчас: ${languageLabel(systemLang)}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("Оформление", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Тема приложения",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        val options = listOf("Система", "Светлая", "Тёмная")
                        options.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = darkMode == index,
                                onClick = { appVm.setDarkMode(index) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                icon = {},
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            when (darkMode) {
                                1 -> Icons.Rounded.LightMode
                                2 -> Icons.Rounded.DarkMode
                                else -> Icons.Rounded.SettingsBrightness
                            },
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (darkMode) {
                                1 -> "Всегда светлая тема"
                                2 -> "Всегда тёмная тема"
                                else -> "Тема следует настройке системы"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Цвета обоев Android",
                        subtitle = "Material You подбирает палитру под обои. Работает на Android 12+; иначе используется фирменная фиолетово-розовая тема.",
                        checked = dynamicColor,
                        onCheckedChange = { appVm.setDynamicColor(it) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("Контент", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(14.dp)) {
                    SwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Контент 18+ (NSFW)",
                        subtitle = "Разрешить NSFW-персонажей в поиске и рекомендациях. Настройка сохраняется в вашем аккаунте.",
                        checked = (profile?.nsfw ?: 0) > 0,
                        onCheckedChange = { appVm.setNsfw(if (it) 1 else 0) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionTitle("О приложении", modifier = Modifier.padding(horizontal = 2.dp))
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "M3 Waifu ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Неофициальный клиент hiwaifu.com на Kotlin и Jetpack Compose с Material 3 Expressive. " +
                            "В приложении нет рекламы и сторонних трекеров. Аккаунт, персонажи и переписка хранятся на серверах hiwaifu.com.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { confirmLogout = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorContainer,
                    contentColor = colors.onErrorContainer,
                ),
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Выйти из аккаунта", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Вход выполнен через официальный API hiwaifu.com. Приложение не содержит рекламных SDK.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(28.dp))
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
        )
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            langMode = langMode,
            selectedCode = effectiveLang,
            systemLang = systemLang,
            onSelect = { mode, code ->
                showLanguagePicker = false
                appVm.setLanguage(mode, code)
            },
            onDismiss = { showLanguagePicker = false },
        )
    }

    if (confirmLogout) {
        val isGuest = profile?.login_type == "guest" || profile?.email.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            icon = { Icon(Icons.Rounded.Logout, contentDescription = null) },
            title = { Text("Выйти из аккаунта?") },
            text = {
                Text(
                    if (isGuest) {
                        "Вы вошли как гость. После выхода этот гостевой аккаунт и его переписка останутся на сервере, " +
                            "но войти в них снова с этого устройства будет нельзя — новый гостевой аккаунт будет создан с нуля."
                    } else {
                        "Чтобы снова войти, понадобятся email, пароль и код с картинки."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        appVm.logout()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    langMode: Int,
    selectedCode: String,
    systemLang: String,
    onSelect: (mode: Int, code: String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Язык общения и перевода") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(0, systemLang) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = langMode == 0, onClick = null)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Как в системе", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Язык устройства: ${languageLabel(systemLang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "Выбрать язык вручную",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp),
                )
                LANGUAGE_OPTIONS.forEach { option ->
                    val selected = langMode == 1 && selectedCode == option.code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(1, option.code) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
