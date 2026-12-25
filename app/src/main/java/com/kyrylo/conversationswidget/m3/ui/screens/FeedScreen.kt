package com.kyrylo.conversationswidget.m3.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.R
import com.kyrylo.conversationswidget.m3.data.LocaleHelper
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.parser.NotificationFilterRules
import com.kyrylo.conversationswidget.m3.ui.MainUiState
import com.kyrylo.conversationswidget.m3.widget.ExpressiveWidgetBitmapRenderer
import com.kyrylo.conversationswidget.m3.widget.WidgetDynamicPalette

@Composable
fun FeedScreen(
    uiState: MainUiState,
    hasLivePendingIntent: (String) -> Boolean,
    onConversationClick: (ConversationItem) -> Unit,
    onResyncNow: () -> Unit,
    onClearHistory: () -> Unit,
) {
    val context = LocalContext.current
    val isUkrainian = LocaleHelper.isUkrainian(context)
    val avatarCache = remember(context) {
        (context.applicationContext as ConversationsWidgetApp).container.avatarCache
    }
    val palette = remember(context, context.resources.configuration.uiMode) {
        WidgetDynamicPalette.resolve(context)
    }
    val items = uiState.displayState.conversations

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onResyncNow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(context.getString(R.string.btn_sync_from_shade), maxLines = 1, softWrap = false)
            }

            if (!uiState.settings.demoMode) {
                OutlinedButton(
                    onClick = onClearHistory,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(context.getString(R.string.btn_clear), maxLines = 1, softWrap = false)
                }
            }
        }

        if (items.isEmpty()) {
            val badge = remember(palette) {
                ExpressiveWidgetBitmapRenderer.renderEmptyStateBadge(context, palette, 72f).asImageBitmap()
            }
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(bitmap = badge, contentDescription = null, modifier = Modifier.size(72.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = context.getString(R.string.empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = context.getString(R.string.empty_feed_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return
        }

        val now = remember(items) { System.currentTimeMillis() }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.key }) { item ->
                val isLive = !item.isDemo && hasLivePendingIntent(item.key)
                val cardBgInt = if (item.unreadCount > 0) palette.cardContainerUnread else palette.cardContainer
                val avatarBmp = remember(item.key, item.unreadCount, item.avatarPath, palette) {
                    ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
                        context = context,
                        item = item,
                        avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
                        appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
                        palette = palette,
                        cutoutBgColor = cardBgInt,
                        sizeDp = 50f,
                        showUnreadBadge = false,
                        showMessengerBadge = true,
                    ).asImageBitmap()
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (item.unreadCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                        .clickable { onConversationClick(item) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        bitmap = avatarBmp,
                        contentDescription = item.title,
                        modifier = Modifier.size(50.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = NotificationFilterRules.formatRelativeTime(item.timestampMillis, now, isUkrainian),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.formattedPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MiniTag(text = item.appLabel)
                            MiniTag(
                                text = when {
                                    item.isDemo -> context.getString(R.string.demo_badge)
                                    isLive -> context.getString(R.string.tag_direct_chat)
                                    else -> context.getString(R.string.tag_fallback_app)
                                }
                            )
                            if (item.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = item.unreadCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MiniTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
