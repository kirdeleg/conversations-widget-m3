package com.kyrylo.conversationswidget.m3.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyrylo.conversationswidget.m3.R
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.WidgetSizePreset
import com.kyrylo.conversationswidget.m3.ui.MainUiState
import com.kyrylo.conversationswidget.m3.ui.components.WidgetLivePreviewCard

@Composable
fun WidgetHomeScreen(
    uiState: MainUiState,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onSelectPreviewSize: (WidgetSizePreset) -> Unit,
    onSelectDisplayMode: (DisplayMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    onResyncNow: () -> Unit,
    onConversationClick: (ConversationItem) -> Unit,
) {
    val ctx = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Notification Access & Android 13-16 Restricted Settings card
        item {
            NotificationAccessCard(
                accessGranted = uiState.notificationAccessGranted,
                listenerConnected = uiState.listenerConnected,
                enabledAppsCount = uiState.settings.enabledPackages.size,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onOpenAppDetails = onOpenAppDetails,
                onResyncNow = onResyncNow,
            )
        }

        // 2. Live 4-size Widget Preview
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = ctx.getString(R.string.preview_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = ctx.getString(R.string.preview_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        WidgetSizePreset.entries.forEachIndexed { index, preset ->
                            SegmentedButton(
                                selected = uiState.selectedPreviewSize == preset,
                                onClick = { onSelectPreviewSize(preset) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = WidgetSizePreset.entries.size,
                                ),
                                label = { Text(preset.label) },
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        WidgetLivePreviewCard(
                            sizePreset = uiState.selectedPreviewSize,
                            state = uiState.displayState,
                            onConversationClick = onConversationClick,
                        )
                    }

                    Button(
                        onClick = onPinWidget,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(ctx.getString(R.string.btn_add_widget))
                    }
                }
            }
        }

        // 3. Display Mode (Unread Only vs Recent Conversations)
        item {
            DisplayModeCard(
                currentMode = uiState.settings.displayMode,
                onSelectMode = onSelectDisplayMode,
            )
        }

        // 4. Language Selector (System / Українська / English)
        item {
            LanguageCard(
                currentLanguage = uiState.settings.language,
                onSelectLanguage = onSelectLanguage,
            )
        }

        // 5. Demo Mode switch
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.settings.demoMode) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDemoMode(!uiState.settings.demoMode) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.settings.demoMode) {
                                    MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = if (uiState.settings.demoMode) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ctx.getString(R.string.demo_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.settings.demoMode) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = ctx.getString(R.string.demo_mode_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.settings.demoMode) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = uiState.settings.demoMode,
                        onCheckedChange = onToggleDemoMode,
                    )
                }
            }
        }

        // 6. Made in Ukraine card
        item {
            MadeInUkraineCard()
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

private const val URL_UNITED24 = "https://u24.gov.ua/donate"
private const val URL_COME_BACK_ALIVE = "https://savelife.in.ua/en/donate-en/"

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@Composable
private fun MadeInUkraineCard() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(cs.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = cs.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ctx.getString(R.string.section_ukraine_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Text(
                        text = ctx.getString(R.string.section_ukraine_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = ctx.getString(R.string.section_ukraine_body),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )

            Button(
                onClick = { openExternalUrl(ctx, URL_UNITED24) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(ctx.getString(R.string.donate_u24_label))
            }

            FilledTonalButton(
                onClick = { openExternalUrl(ctx, URL_COME_BACK_ALIVE) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(ctx.getString(R.string.donate_savelife_label))
            }
        }
    }
}

@Composable
private fun LanguageCard(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val ctx = LocalContext.current
    val options = listOf(
        AppLanguage.SYSTEM to ctx.getString(R.string.language_system),
        AppLanguage.UKRAINIAN to ctx.getString(R.string.language_ukrainian),
        AppLanguage.ENGLISH to ctx.getString(R.string.language_english),
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = ctx.getString(R.string.language_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = ctx.getString(R.string.language_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (lang, label) ->
                    SegmentedButton(
                        selected = currentLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size,
                        ),
                        label = { Text(label, maxLines = 1, softWrap = false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(
    accessGranted: Boolean,
    listenerConnected: Boolean,
    enabledAppsCount: Int,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onResyncNow: () -> Unit,
) {
    val ctx = LocalContext.current
    var showRestrictedGuide by rememberSaveable { mutableStateOf(!accessGranted) }

    val containerColor = if (accessGranted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val onContainerColor = if (accessGranted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(onContainerColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (accessGranted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = onContainerColor,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (accessGranted) {
                            ctx.getString(R.string.access_granted_title)
                        } else {
                            ctx.getString(R.string.access_needed_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = onContainerColor,
                    )
                    Text(
                        text = when {
                            accessGranted && listenerConnected ->
                                ctx.getString(R.string.access_connected_subtitle, enabledAppsCount)
                            accessGranted ->
                                ctx.getString(R.string.access_connecting_subtitle, enabledAppsCount)
                            else ->
                                ctx.getString(R.string.access_needed_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainerColor.copy(alpha = 0.85f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!accessGranted) {
                    Button(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(ctx.getString(R.string.btn_grant_access), maxLines = 1, softWrap = false)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onResyncNow,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(ctx.getString(R.string.btn_refresh), maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(ctx.getString(R.string.btn_settings), maxLines = 1, softWrap = false)
                    }
                }
            }

            // Android 13-16 Restricted Settings helper
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(onContainerColor.copy(alpha = 0.08f))
                    .clickable { showRestrictedGuide = !showRestrictedGuide }
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = onContainerColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ctx.getString(R.string.restricted_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = onContainerColor,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showRestrictedGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = onContainerColor,
                    )
                }

                AnimatedVisibility(visible = showRestrictedGuide) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = ctx.getString(R.string.restricted_steps),
                            style = MaterialTheme.typography.bodySmall,
                            color = onContainerColor.copy(alpha = 0.9f),
                        )
                        FilledTonalButton(
                            onClick = onOpenAppDetails,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(ctx.getString(R.string.btn_open_app_info))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayModeCard(
    currentMode: DisplayMode,
    onSelectMode: (DisplayMode) -> Unit,
) {
    val ctx = LocalContext.current
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = ctx.getString(R.string.display_mode_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            ModeOptionTile(
                title = ctx.getString(R.string.mode_unread_title),
                subtitle = ctx.getString(R.string.mode_unread_subtitle),
                icon = Icons.Rounded.MarkChatUnread,
                selected = currentMode == DisplayMode.UNREAD_ONLY,
                onClick = { onSelectMode(DisplayMode.UNREAD_ONLY) },
            )

            ModeOptionTile(
                title = ctx.getString(R.string.mode_recent_title),
                subtitle = ctx.getString(R.string.mode_recent_subtitle),
                icon = Icons.Rounded.History,
                selected = currentMode == DisplayMode.RECENT_CONVERSATIONS,
                onClick = { onSelectMode(DisplayMode.RECENT_CONVERSATIONS) },
            )
        }
    }
}

@Composable
private fun ModeOptionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.8f),
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
