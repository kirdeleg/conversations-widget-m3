package com.kyrylo.conversationswidget.m3.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import kotlin.math.floor
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.MainActivity
import com.kyrylo.conversationswidget.m3.R
import com.kyrylo.conversationswidget.m3.data.LocaleHelper
import com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.parser.NotificationFilterRules
import com.kyrylo.conversationswidget.m3.data.repository.WidgetDisplayState
import com.kyrylo.conversationswidget.m3.launch.OpenConversationActivity

private val PARAM_CONV_KEY = ActionParameters.Key<String>("conv_key")
private val PARAM_PACKAGE = ActionParameters.Key<String>("package_name")
private val PARAM_IS_DEMO = ActionParameters.Key<Boolean>("is_demo")

class OpenConversationAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val convKey = parameters[PARAM_CONV_KEY].orEmpty()
        val pkg = parameters[PARAM_PACKAGE].orEmpty()
        val isDemo = parameters[PARAM_IS_DEMO] == true
        val intent = OpenConversationActivity.createIntent(
            context = context,
            conversationKey = convKey,
            packageName = pkg,
            isDemo = isDemo,
        )
        runCatching { context.startActivity(intent) }
    }
}

class OpenCompanionAppAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching { context.startActivity(intent) }
    }
}

class ConversationsGlanceWidget : GlanceAppWidget() {

    /**
     * SizeMode.Exact gives us the launcher's true dp height so our scrollable LazyColumn
     * calculates exact per-card height for 4 full cards with zero 5th-card peeking at the bottom.
     */
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ConversationsWidgetApp
        val repo = app.container.repository
        repo.ensureDefaultAppsInitialized()

        val initialSnapshot = repo.preferencesStore.getSnapshot()
        val initialDisplay = repo.buildDisplayState(initialSnapshot)

        provideContent {
            val displayState by repo.widgetDisplayFlow.collectAsState(initial = initialDisplay)
            GlanceTheme {
                ConversationsWidgetRoot(
                    state = displayState,
                    avatarCache = app.container.avatarCache,
                )
            }
        }
    }
}

private enum class ResponsiveLayout {
    STRIP_4X1,
    GRID_2X2,
    SCROLL_3,
    SCROLL_4,
}

@Composable
private fun ConversationsWidgetRoot(
    state: WidgetDisplayState,
    avatarCache: AvatarCacheManager,
) {
    val baseContext = LocalContext.current
    val localizedContext = LocaleHelper.localizedContext(baseContext, state.language)
    val isUkrainian = LocaleHelper.isUkrainian(state.language)
    val size = LocalSize.current
    val palette = WidgetDynamicPalette.resolve(baseContext)

    val layout = when {
        size.height < 105.dp -> ResponsiveLayout.STRIP_4X1
        size.width < 220.dp -> ResponsiveLayout.GRID_2X2
        size.height < 235.dp -> ResponsiveLayout.SCROLL_3
        else -> ResponsiveLayout.SCROLL_4
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(ColorProvider(Color(palette.widgetSurface))),
    ) {
        when (layout) {
            ResponsiveLayout.STRIP_4X1 -> Strip4x1Content(baseContext, localizedContext, state, avatarCache, palette)
            ResponsiveLayout.GRID_2X2 -> Grid2x2Content(baseContext, localizedContext, state, avatarCache, palette)
            ResponsiveLayout.SCROLL_3 -> ExactScrollableCardsContent(
                context = baseContext,
                localizedContext = localizedContext,
                isUkrainian = isUkrainian,
                state = state,
                avatarCache = avatarCache,
                palette = palette,
                widgetHeightDp = size.height.value,
                visibleSlots = 3,
            )
            ResponsiveLayout.SCROLL_4 -> ExactScrollableCardsContent(
                context = baseContext,
                localizedContext = localizedContext,
                isUkrainian = isUkrainian,
                state = state,
                avatarCache = avatarCache,
                palette = palette,
                widgetHeightDp = size.height.value,
                visibleSlots = 4,
            )
        }
    }
}

/**
 * 4×1 (Variant A): Horizontal strip of up to 5 organic M3 avatars with unread badge + messenger mini-icon.
 */
@Composable
private fun Strip4x1Content(
    context: Context,
    localizedContext: Context,
    state: WidgetDisplayState,
    avatarCache: AvatarCacheManager,
    palette: WidgetDynamicPalette,
) {
    if (state.conversations.isEmpty()) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .clickable(actionRunCallback<OpenCompanionAppAction>())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val badge = ExpressiveWidgetBitmapRenderer.renderEmptyStateBadge(context, palette, sizeDp = 36f)
            Image(
                provider = ImageProvider(badge),
                contentDescription = null,
                modifier = GlanceModifier.size(36.dp),
            )
            Spacer(GlanceModifier.width(12.dp))
            Text(
                text = localizedContext.getString(R.string.empty_title),
                style = TextStyle(
                    color = ColorProvider(Color(palette.onSurface)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
        return
    }

    val itemsToShow = state.conversations.take(5)
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        itemsToShow.forEach { item ->
            val avatarBmp = ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
                context = context,
                item = item,
                avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
                appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
                palette = palette,
                cutoutBgColor = palette.widgetSurface,
                sizeDp = 50f,
                showUnreadBadge = true,
                showMessengerBadge = true,
            )
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .clickable(openChatAction(item)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(avatarBmp),
                    contentDescription = item.title,
                    modifier = GlanceModifier.size(50.dp),
                )
            }
        }
    }
}

/**
 * 2×2 (Variant B): Compact 2×2 grid of up to 4 conversation avatar tiles (name + unread badge + messenger icon).
 */
@Composable
private fun Grid2x2Content(
    context: Context,
    localizedContext: Context,
    state: WidgetDisplayState,
    avatarCache: AvatarCacheManager,
    palette: WidgetDynamicPalette,
) {
    if (state.conversations.isEmpty()) {
        CenteredEmptyState(context, localizedContext, palette, compact = true)
        return
    }

    val itemsToShow = state.conversations.take(4)
    val rows = itemsToShow.chunked(2)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(10.dp),
    ) {
        rows.forEachIndexed { rowIdx, rowItems ->
            if (rowIdx > 0) Spacer(GlanceModifier.height(6.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rowItems.forEachIndexed { colIdx, item ->
                    if (colIdx > 0) Spacer(GlanceModifier.width(6.dp))
                    GridAvatarTile(
                        context = context,
                        item = item,
                        avatarCache = avatarCache,
                        palette = palette,
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(GlanceModifier.width(6.dp))
                    Spacer(GlanceModifier.defaultWeight().fillMaxHeight())
                }
            }
        }
        if (rows.size == 1) {
            Spacer(GlanceModifier.height(6.dp))
            Spacer(GlanceModifier.fillMaxWidth().defaultWeight())
        }
    }
}

@Composable
private fun GridAvatarTile(
    context: Context,
    item: ConversationItem,
    avatarCache: AvatarCacheManager,
    palette: WidgetDynamicPalette,
    modifier: GlanceModifier,
) {
    val tileBg = if (item.unreadCount > 0) palette.cardContainerUnread else palette.cardContainer
    val avatarBmp = ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
        context = context,
        item = item,
        avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
        appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
        palette = palette,
        cutoutBgColor = tileBg,
        sizeDp = 42f,
        showUnreadBadge = true,
        showMessengerBadge = true,
    )

    Column(
        modifier = modifier
            .cornerRadius(20.dp)
            .background(ColorProvider(Color(tileBg)))
            .clickable(openChatAction(item))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(avatarBmp),
            contentDescription = item.title,
            modifier = GlanceModifier.size(42.dp),
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = item.title,
            style = TextStyle(
                color = ColorProvider(Color(palette.onSurface)),
                fontSize = 11.sp,
                fontWeight = if (item.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

/**
 * 4×3: Compact expressive header + 3–4 pill conversation cards with 1-line preview, relative time, unread pill.
 */
/**
 * Scrollable LazyColumn sized dynamically to the launcher's exact dp height so that
 * exactly [visibleSlots] full cards fill the viewport with zero next-card peeking at the bottom,
 * while swiping smoothly scrolls through all stored conversations (up to 30).
 */
@Composable
private fun ExactScrollableCardsContent(
    context: Context,
    localizedContext: Context,
    isUkrainian: Boolean,
    state: WidgetDisplayState,
    avatarCache: AvatarCacheManager,
    palette: WidgetDynamicPalette,
    widgetHeightDp: Float,
    visibleSlots: Int,
) {
    val outerPadDp = 10f
    val gapDp = 6f
    val viewportHeightDp = (widgetHeightDp - outerPadDp * 2f).coerceAtLeast(150f)
    val totalGapsBetweenVisible = gapDp * (visibleSlots - 1)
    // floor() keeps the last visible card 100% unclipped while the gap (6dp > max 3dp remainder)
    // pushes the (visibleSlots + 1)-th card completely below the LazyColumn clip boundary.
    val cardHeightDp = floor((viewportHeightDp - totalGapsBetweenVisible) / visibleSlots.toFloat())
        .coerceIn(52f, 92f)
    val avatarSizeDp = when {
        cardHeightDp >= 64f -> 44f
        cardHeightDp >= 56f -> 40f
        else -> 36f
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(outerPadDp.dp),
    ) {
        if (state.conversations.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.Center,
            ) {
                CenteredEmptyState(context, localizedContext, palette, compact = false)
            }
        } else {
            val now = System.currentTimeMillis()
            val lastIndex = state.conversations.lastIndex
            LazyColumn(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
            ) {
                items(state.conversations.indices.toList(), itemId = { idx ->
                    state.conversations[idx].key.hashCode().toLong()
                }) { idx ->
                    val item = state.conversations[idx]
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        ConversationPillCard(
                            context = context,
                            isUkrainian = isUkrainian,
                            item = item,
                            avatarCache = avatarCache,
                            palette = palette,
                            nowMillis = now,
                            previewMaxLines = 1,
                            avatarSizeDp = avatarSizeDp,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(cardHeightDp.dp),
                        )
                        if (idx < lastIndex) {
                            Spacer(GlanceModifier.height(gapDp.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationPillCard(
    context: Context,
    isUkrainian: Boolean,
    item: ConversationItem,
    avatarCache: AvatarCacheManager,
    palette: WidgetDynamicPalette,
    nowMillis: Long,
    previewMaxLines: Int,
    avatarSizeDp: Float,
    modifier: GlanceModifier,
) {
    val cardBg = if (item.unreadCount > 0) palette.cardContainerUnread else palette.cardContainer
    val avatarBmp = ExpressiveWidgetBitmapRenderer.renderAvatarWithBadges(
        context = context,
        item = item,
        avatarBitmap = avatarCache.loadAvatarBitmap(item.avatarPath),
        appIconBitmap = avatarCache.getOrCacheAppIcon(item.packageName),
        palette = palette,
        cutoutBgColor = cardBg,
        sizeDp = avatarSizeDp,
        showUnreadBadge = false,
        showMessengerBadge = true,
    )
    val relTime = NotificationFilterRules.formatRelativeTime(item.timestampMillis, nowMillis, isUkrainian)

    Row(
        modifier = modifier
            .cornerRadius(22.dp)
            .background(ColorProvider(Color(cardBg)))
            .clickable(openChatAction(item))
            .padding(horizontal = 10.dp, vertical = if (previewMaxLines == 1) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(avatarBmp),
            contentDescription = item.title,
            modifier = GlanceModifier.size(avatarSizeDp.dp),
        )
        Spacer(GlanceModifier.width(10.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = TextStyle(
                        color = ColorProvider(Color(palette.onSurface)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = relTime,
                    style = TextStyle(
                        color = ColorProvider(Color(palette.onSurfaceVariant)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }

            Spacer(GlanceModifier.height(2.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.formattedPreview,
                    style = TextStyle(
                        color = ColorProvider(Color(palette.onSurfaceVariant)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = previewMaxLines,
                    modifier = GlanceModifier.defaultWeight(),
                )

                if (item.unreadCount > 0) {
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(12.dp)
                            .background(ColorProvider(Color(palette.primary)))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (item.unreadCount > 99) "99+" else item.unreadCount.toString(),
                            style = TextStyle(
                                color = ColorProvider(Color(palette.onPrimary)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredEmptyState(
    context: Context,
    localizedContext: Context,
    palette: WidgetDynamicPalette,
    compact: Boolean,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionRunCallback<OpenCompanionAppAction>())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val badgeSize = if (compact) 48f else 62f
        val badge = ExpressiveWidgetBitmapRenderer.renderEmptyStateBadge(context, palette, sizeDp = badgeSize)
        Image(
            provider = ImageProvider(badge),
            contentDescription = null,
            modifier = GlanceModifier.size(badgeSize.dp),
        )
        Spacer(GlanceModifier.height(if (compact) 8.dp else 12.dp))
        Text(
            text = localizedContext.getString(R.string.empty_title),
            style = TextStyle(
                color = ColorProvider(Color(palette.onSurface)),
                fontSize = if (compact) 14.sp else 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
        if (!compact) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = localizedContext.getString(R.string.empty_subtitle),
                style = TextStyle(
                    color = ColorProvider(Color(palette.onSurfaceVariant)),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun openChatAction(item: ConversationItem) = actionRunCallback<OpenConversationAction>(
    actionParametersOf(
        PARAM_CONV_KEY to item.key,
        PARAM_PACKAGE to item.packageName,
        PARAM_IS_DEMO to item.isDemo,
    )
)
