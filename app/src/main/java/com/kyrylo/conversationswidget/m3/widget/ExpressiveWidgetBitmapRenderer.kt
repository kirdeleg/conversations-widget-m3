package com.kyrylo.conversationswidget.m3.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.ColorInt
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.kyrylo.conversationswidget.m3.data.model.AvatarShape
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * High-DPI Canvas renderer for Material 3 Expressive organic shapes (androidx.graphics.shapes),
 * contact avatars with messenger mini-icon & unread pill cutouts, and empty-state emblems.
 * Bitmaps are capped tightly in pixel dimensions so RemoteViews IPC remains lightweight.
 */
object ExpressiveWidgetBitmapRenderer {

    private fun dpToPx(context: Context, dp: Float): Float =
        dp * context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)

    fun renderAvatarWithBadges(
        context: Context,
        item: ConversationItem,
        avatarBitmap: Bitmap?,
        appIconBitmap: Bitmap?,
        palette: WidgetDynamicPalette,
        @ColorInt cutoutBgColor: Int,
        sizeDp: Float,
        showUnreadBadge: Boolean,
        showMessengerBadge: Boolean = true,
    ): Bitmap {
        val totalPx = dpToPx(context, sizeDp).roundToInt().coerceIn(56, 168)
        val bitmap = Bitmap.createBitmap(totalPx, totalPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Leave subtle breathing room around edges for overlapping corner badges
        val pad = if (showUnreadBadge) totalPx * 0.075f else totalPx * 0.045f
        val avatarSize = totalPx - pad * 2f
        val cx = totalPx / 2f
        val cy = totalPx / 2f

        val shapePath = buildShapePath(item.expressiveShape, cx, cy, avatarSize)

        // 1. Draw avatar photo clipped to organic M3 shape, or Dynamic Color monogram
        val (monoBg, monoFg) = palette.monogramColorsFor(item.key.hashCode())
        if (avatarBitmap != null && !avatarBitmap.isRecycled) {
            canvas.save()
            canvas.clipPath(shapePath)
            val dst = RectF(cx - avatarSize / 2f, cy - avatarSize / 2f, cx + avatarSize / 2f, cy + avatarSize / 2f)
            val src = centerCropRect(avatarBitmap.width, avatarBitmap.height)
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(avatarBitmap, src, dst, imgPaint)
            canvas.restore()
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = monoBg
                style = Paint.Style.FILL
            }
            canvas.drawPath(shapePath, bgPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = monoFg
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                textSize = avatarSize * if (item.initials.length <= 1) 0.44f else 0.36f
            }
            val fm = textPaint.fontMetrics
            val baselineY = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(item.initials, cx, baselineY, textPaint)
        }

        // 2. Messenger mini-icon badge at bottom-end with surface cutout ring
        if (showMessengerBadge) {
            val badgeRadius = (totalPx * 0.195f).coerceAtLeast(10f)
            val ringWidth = max(2f, totalPx * 0.032f)
            val bx = totalPx - badgeRadius - ringWidth * 0.45f
            val by = totalPx - badgeRadius - ringWidth * 0.45f

            val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cutoutBgColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(bx, by, badgeRadius + ringWidth, cutoutPaint)

            if (appIconBitmap != null && !appIconBitmap.isRecycled) {
                val clipCircle = Path().apply {
                    addCircle(bx, by, badgeRadius, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipCircle)
                val dst = RectF(bx - badgeRadius, by - badgeRadius, bx + badgeRadius, by + badgeRadius)
                val src = centerCropRect(appIconBitmap.width, appIconBitmap.height)
                val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(appIconBitmap, src, dst, imgPaint)
                canvas.restore()
            } else {
                // Pure Dynamic Color fallback mini-badge (e.g. demo mode or uninstalled app)
                val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.chipContainer
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(bx, by, badgeRadius, badgeBg)

                val shortText = item.shortAppBadge.take(2).uppercase()
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.onChipContainer
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                    textSize = badgeRadius * if (shortText.length == 1) 1.05f else 0.85f
                }
                val fm = textPaint.fontMetrics
                canvas.drawText(shortText, bx, by - (fm.ascent + fm.descent) / 2f, textPaint)
            }
        }

        // 3. Optional top-end unread count pill (used in 4x1 & 2x2 avatar-centric sizes)
        if (showUnreadBadge && item.unreadCount > 0) {
            val badgeText = if (item.unreadCount > 99) "99+" else item.unreadCount.toString()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onPrimary
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                textSize = totalPx * 0.21f
            }
            val textWidth = textPaint.measureText(badgeText)
            val pillHeight = (totalPx * 0.32f).coerceAtLeast(18f)
            val pillWidth = max(pillHeight, textWidth + pillHeight * 0.56f)
            val ringPad = max(2f, totalPx * 0.03f)

            val right = totalPx - ringPad * 0.4f
            val top = ringPad * 0.4f
            val left = (right - pillWidth).coerceAtLeast(ringPad)
            val bottom = top + pillHeight

            val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cutoutBgColor
                style = Paint.Style.FILL
            }
            val outerRect = RectF(left - ringPad, top - ringPad, right + ringPad, bottom + ringPad)
            canvas.drawRoundRect(outerRect, (pillHeight + ringPad * 2f) / 2f, (pillHeight + ringPad * 2f) / 2f, cutoutPaint)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primary
                style = Paint.Style.FILL
            }
            val innerRect = RectF(left, top, right, bottom)
            canvas.drawRoundRect(innerRect, pillHeight / 2f, pillHeight / 2f, fillPaint)

            val fm = textPaint.fontMetrics
            val baseline = innerRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(badgeText, innerRect.centerX(), baseline, textPaint)
        }

        return bitmap
    }

    fun renderEmptyStateBadge(
        context: Context,
        palette: WidgetDynamicPalette,
        sizeDp: Float,
    ): Bitmap {
        val px = dpToPx(context, sizeDp).roundToInt().coerceIn(48, 160)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val polygon = RoundedPolygon.star(
            numVerticesPerRadius = 10,
            radius = 1f,
            innerRadius = 0.86f,
            rounding = CornerRounding(radius = 0.28f),
        )
        val path = polygonToCenteredPath(polygon, px / 2f, px / 2f, px * 0.92f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryContainer
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, bgPaint)

        // Crisp expressive checkmark
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onPrimaryContainer
            style = Paint.Style.STROKE
            strokeWidth = px * 0.085f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val checkPath = Path().apply {
            moveTo(px * 0.33f, px * 0.51f)
            lineTo(px * 0.45f, px * 0.63f)
            lineTo(px * 0.68f, px * 0.38f)
        }
        canvas.drawPath(checkPath, checkPaint)
        return bitmap
    }

    fun renderSettingsIconButton(
        context: Context,
        palette: WidgetDynamicPalette,
        sizeDp: Float = 30f,
    ): Bitmap {
        val px = dpToPx(context, sizeDp).roundToInt().coerceIn(44, 96)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardContainer
            style = Paint.Style.FILL
        }
        val r = px * 0.36f
        canvas.drawRoundRect(RectF(1f, 1f, px - 1f, px - 1f), r, r, bgPaint)

        // Minimal M3 tune/sliders icon (3 horizontal lines with staggered knobs)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            style = Paint.Style.STROKE
            strokeWidth = px * 0.068f
            strokeCap = Paint.Cap.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            style = Paint.Style.FILL
        }

        val left = px * 0.27f
        val right = px * 0.73f
        val ys = floatArrayOf(px * 0.33f, px * 0.50f, px * 0.67f)
        val knobXs = floatArrayOf(px * 0.42f, px * 0.60f, px * 0.46f)
        val knobR = px * 0.072f

        for (i in ys.indices) {
            canvas.drawLine(left, ys[i], right, ys[i], linePaint)
            canvas.drawCircle(knobXs[i], ys[i], knobR, dotPaint)
        }
        return bitmap
    }

    private fun buildShapePath(shape: AvatarShape, cx: Float, cy: Float, size: Float): Path {
        return when (shape) {
            AvatarShape.SQUIRCLE -> {
                val half = size / 2f
                val corner = size * 0.35f
                Path().apply {
                    addRoundRect(RectF(cx - half, cy - half, cx + half, cy + half), corner, corner, Path.Direction.CW)
                }
            }

            AvatarShape.CLOVER -> {
                val polygon = RoundedPolygon.star(
                    numVerticesPerRadius = 4,
                    radius = 1f,
                    innerRadius = 0.74f,
                    rounding = CornerRounding(radius = 0.42f),
                )
                polygonToCenteredPath(polygon, cx, cy, size)
            }

            AvatarShape.COOKIE_8 -> {
                val polygon = RoundedPolygon.star(
                    numVerticesPerRadius = 8,
                    radius = 1f,
                    innerRadius = 0.87f,
                    rounding = CornerRounding(radius = 0.28f),
                )
                polygonToCenteredPath(polygon, cx, cy, size)
            }

            AvatarShape.SOFT_BURST -> {
                val polygon = RoundedPolygon.star(
                    numVerticesPerRadius = 6,
                    radius = 1f,
                    innerRadius = 0.84f,
                    rounding = CornerRounding(radius = 0.35f),
                )
                polygonToCenteredPath(polygon, cx, cy, size)
            }
        }
    }

    private fun polygonToCenteredPath(
        polygon: RoundedPolygon,
        cx: Float,
        cy: Float,
        targetSize: Float,
    ): Path {
        val rawPath = polygon.toPath()
        val bounds = RectF()
        rawPath.computeBounds(bounds, true)
        val maxDim = max(bounds.width(), bounds.height()).coerceAtLeast(0.001f)
        val scale = targetSize / maxDim
        val matrix = Matrix().apply {
            postTranslate(-bounds.centerX(), -bounds.centerY())
            postScale(scale, scale)
            postTranslate(cx, cy)
        }
        rawPath.transform(matrix)
        return rawPath
    }

    private fun centerCropRect(width: Int, height: Int): Rect {
        val side = min(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        return Rect(left, top, left + side, top + side)
    }
}
