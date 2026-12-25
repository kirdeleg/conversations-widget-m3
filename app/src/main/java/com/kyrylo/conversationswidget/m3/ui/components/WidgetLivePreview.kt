package com.kyrylo.conversationswidget.m3.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.R
import com.kyrylo.conversationswidget.m3.data.LocaleHelper
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.WidgetSizePreset
import com.kyrylo.conversationswidget.m3.data.parser.NotificationFilterRules
import com.kyrylo.conversationswidget.m3.data.repository.WidgetDisplayState
import com.kyrylo.conversationswidget.m3.widget.ExpressiveWidgetBitmapRenderer
import com.kyrylo.conversationswidget.m3.widget.WidgetDynamicPalette

/**
 * Interactive 1:1 Material 3 Expressive preview of all 4 widget sizes (4×1, 2×2, 4×3, 4×4)
 * using the exact same Dynamic Color palette and organic M3 shape renderer as the Glance widget.
 */
@Composable
fun WidgetLivePreviewCard(
    sizePreset: WidgetSizePreset,
    state: WidgetDisplayState,
    onConversationClick: (ConversationItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val avatarCache = remember(context) {
        (context.applicationContext as ConversationsWidgetApp).container.avatarCache
    }
    val palette = remember(context, context.resources.configuration.uiMode) {
        WidgetDynamicPalette.resolve(context)
    }

    val boxModifier = when (sizePreset) {
        WidgetSizePreset.SIZE_4X1 -> Modifier.fillMaxWidth().height(76.dp)
        WidgetSizePreset.SIZE_2X2 -> Modifier.width(196.dp).height(196.dp)
        WidgetSizePreset.SIZE_4X3 -> Modifier.fillMaxWidth().height(230.dp)
        WidgetSizePreset.SIZE_4X4 -> Modifier.fillMaxWidth().height(302.dp)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = boxModifier
                .clip(RoundedCornerShape(28.dp))
                .background(Color(palette.widgetSurface)),
        ) {
            when (sizePreset) {
                WidgetSizePreset.SIZE_4X1 -> Preview4x1(state, avatarCache, palette, onConversationClick)
                WidgetSizePreset.SIZE_2X2 -> Preview2x2(state, avatarCache, palette, onConversationClick)
                WidgetSizePreset.SIZE_4X3 -> Preview4x3(state, avatarCache, palette, onConversationClick)
                WidgetSizePreset.SIZE_4X4 -> Preview4x4(state, avatarCache, palette, onConversationClick)
            }
        }
    }
}

@Composable
private fun Preview4x1(
    state: WidgetDisplayState,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    onConversationClick: (ConversationItem) -> Unit,
) {
    val context = LocalContext.current
    if (state.conversations.isEmpty()) {
        val badge = remember(palette) {
            ExpressiveWidgetBitmapRenderer.renderEmptyStateBadge(context, palette, 36f).asImageBitmap()
        }
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Image(bitmap = badge, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = context.getString(R.string.empty_title),
                color = Color(palette.onSurface),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        state.conversations.take(5).forEach { item ->
            val bmp = remember(item.key, item.unreadCount, item.avatarPath, palette) {
                ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
                    context = context,
                    item = item,
                    avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
                    appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
                    palette = palette,
                    cutoutBgColor = palette.widgetSurface,
                    sizeDp = 50f,
                    showUnreadBadge = true,
                    showMessengerBadge = true,
                ).asImageBitmap()
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onConversationClick(item) },
                contentAlignment = Alignment.Center,
            ) {
                Image(bitmap = bmp, contentDescription = item.title, modifier = Modifier.size(50.dp))
            }
        }
    }
}

@Composable
private fun Preview2x2(
    state: WidgetDisplayState,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    onConversationClick: (ConversationItem) -> Unit,
) {
    if (state.conversations.isEmpty()) {
        PreviewEmptyCentered(palette, compact = true)
        return
    }
    val context = LocalContext.current
    val rows = state.conversations.take(4).chunked(2)
    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowItems.forEach { item ->
                    val tileBg = if (item.unreadCount > 0) palette.cardContainerUnread else palette.cardContainer
                    val bmp = remember(item.key, item.unreadCount, item.avatarPath, palette) {
                        ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
                            context = context,
                            item = item,
                            avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
                            appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
                            palette = palette,
                            cutoutBgColor = tileBg,
                            sizeDp = 44f,
                            showUnreadBadge = true,
                            showMessengerBadge = true,
                        ).asImageBitmap()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(tileBg))
                            .clickable { onConversationClick(item) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Image(bitmap = bmp, contentDescription = item.title, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.title,
                            color = Color(palette.onSurface),
                            fontSize = 11.sp,
                            fontWeight = if (item.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        if (rows.size == 1) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Preview4x3(
    state: WidgetDisplayState,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    onConversationClick: (ConversationItem) -> Unit,
) {
    // 3 * 66 + 2 * 6 + 20 outer padding = 230dp exact (zero clipped card, scrollable)
    PreviewScrollableCards(
        state = state,
        avatarCache = avatarCache,
        palette = palette,
        cardHeightDp = 66,
        avatarSizeDp = 42f,
        onConversationClick = onConversationClick,
    )
}

@Composable
private fun Preview4x4(
    state: WidgetDisplayState,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    onConversationClick: (ConversationItem) -> Unit,
) {
    // 4 * 66 + 3 * 6 + 20 outer padding = 302dp exact (zero clipped card, scrollable)
    PreviewScrollableCards(
        state = state,
        avatarCache = avatarCache,
        palette = palette,
        cardHeightDp = 66,
        avatarSizeDp = 44f,
        onConversationClick = onConversationClick,
    )
}

@Composable
private fun PreviewScrollableCards(
    state: WidgetDisplayState,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    cardHeightDp: Int,
    avatarSizeDp: Float,
    onConversationClick: (ConversationItem) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
    ) {
        if (state.conversations.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                PreviewEmptyCentered(palette, compact = false)
            }
            return
        }
        val now = remember(state) { System.currentTimeMillis() }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(state.conversations, key = { it.key }) { item ->
                PreviewPillCard(
                    item = item,
                    avatarCache = avatarCache,
                    palette = palette,
                    nowMillis = now,
                    previewMaxLines = 1,
                    avatarSizeDp = avatarSizeDp,
                    onClick = { onConversationClick(item) },
                    modifier = Modifier.fillMaxWidth().height(cardHeightDp.dp),
                )
            }
        }
    }
}

@Composable
private fun PreviewPillCard(
    item: ConversationItem,
    avatarCache: com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager,
    palette: WidgetDynamicPalette,
    nowMillis: Long,
    previewMaxLines: Int,
    avatarSizeDp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cardBg = if (item.unreadCount > 0) palette.cardContainerUnread else palette.cardContainer
    val bmp = remember(item.key, item.unreadCount, item.avatarPath, palette) {
        ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
            context = context,
            item = item,
            avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
            appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
            palette = palette,
            cutoutBgColor = cardBg,
            sizeDp = avatarSizeDp,
            showUnreadBadge = false,
            showMessengerBadge = true,
        ).asImageBitmap()
    }
    val relTime = NotificationFilterRules.formatRelativeTime(
        timestampMillis = item.timestampMillis,
        nowMillis = nowMillis,
        isUkrainian = LocaleHelper.isUkrainian(context),
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(cardBg))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(bitmap = bmp, contentDescription = item.title, modifier = Modifier.size(avatarSizeDp.dp))
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    color = Color(palette.onSurface),
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = relTime,
                    color = Color(palette.onSurfaceVariant),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.formattedPreview,
                    color = Color(palette.onSurfaceVariant),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = previewMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.unreadCount > 0) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(palette.primary))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (item.unreadCount > 99) "99+" else item.unreadCount.toString(),
                            color = Color(palette.onPrimary),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewEmptyCentered(
    palette: WidgetDynamicPalette,
    compact: Boolean,
) {
    val context = LocalContext.current
    val badgeSize = if (compact) 48f else 62f
    val badge = remember(palette, compact) {
        ExpressiveWidgetBitmapRenderer.renderEmptyStateBadge(context, palette, badgeSize).asImageBitmap()
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(bitmap = badge, contentDescription = null, modifier = Modifier.size(badgeSize.dp))
        Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
        Text(
            text = context.getString(R.string.empty_title),
            color = Color(palette.onSurface),
            fontSize = if (compact) 14.sp else 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        if (!compact) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = context.getString(R.string.empty_subtitle),
                color = Color(palette.onSurfaceVariant),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
