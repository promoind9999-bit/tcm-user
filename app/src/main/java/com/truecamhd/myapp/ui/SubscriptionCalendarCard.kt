package com.truecamhd.myapp.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.data.DashboardResponse
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Subscription date bounds stored as normalized "yyyy-MM-dd" strings (minSdk 24 safe).
 */
data class PlanDateRange(
    val entryDate: String?,
    val expiredDate: String?,
    val isActive: Boolean
)

private enum class DayKind {
    EMPTY,
    OUTSIDE,
    USED,
    REMAINING,
    TODAY_IN_PLAN,
    TODAY_OUTSIDE
}

private data class CalendarDayCell(
    val dayNumber: Int,
    val kind: DayKind,
    val isToday: Boolean
)

private data class CalendarGridData(
    val monthTitle: String,
    val cells: List<CalendarDayCell>,
    val usedCount: Int,
    val remainingCount: Int,
    val expiredDaysAgo: Int,
    val isExpired: Boolean,
    val hasPlanDates: Boolean
)

private val WEEKDAY_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

private val DarkSlateTop = Color(0xFF0F172A)
private val DarkSlateBottom = Color(0xFF1E293B)
private val ExpiredBorder = Color(0xFFE5E7EB)
private val EmeraldAccent = Color(0xFF10B981)
private val EmeraldSoftDark = Color(0xFF10B981).copy(alpha = 0.22f)
private val EmeraldTextDark = Color(0xFF6EE7B7)
private val UsedFillDark = Color.White.copy(alpha = 0.14f)
private val UsedFillLight = Color(0xFFE2E8F0)

/**
 * Interactive 3D flippable wrapper around the Connection / Plan Details card (Front)
 * and a sleek minimal monthly subscription calendar (Back).
 * Strictly uses java.util.Calendar & SimpleDateFormat for minSdk = 24 safety.
 */
@Composable
fun FlippablePlanCard(
    entryDate: String?,
    expiredDate: String?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    frontContent: @Composable (onFlip: () -> Unit) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isFlipped by remember { mutableStateOf(false) }
    var frontHeightDp by remember { mutableStateOf(0.dp) }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "planCardFlipRotation"
    )

    val flipAction: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isFlipped = !isFlipped
    }

    val initialCal = remember(expiredDate, isActive) {
        val cal = Calendar.getInstance()
        if (!isActive && !expiredDate.isNullOrBlank()) {
            parseYmdToInt(expiredDate)?.let { expYmd ->
                cal.set(Calendar.YEAR, expYmd / 10000)
                cal.set(Calendar.MONTH, ((expYmd / 100) % 100) - 1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
        }
        cal
    }

    var displayedYear by remember(initialCal) { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember(initialCal) { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * this.density
            }
    ) {
        if (rotation <= 90f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val h = with(density) { coords.size.height.toDp() }
                        if (h > 0.dp) frontHeightDp = h
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = flipAction
                    )
            ) {
                frontContent(flipAction)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = 180f
                    }
                    .let { base ->
                        if (frontHeightDp > 0.dp) base.heightIn(min = frontHeightDp) else base
                    }
            ) {
                SubscriptionCalendarBackFace(
                    entryDate = entryDate,
                    expiredDate = expiredDate,
                    isActive = isActive,
                    displayedYear = displayedYear,
                    displayedMonth = displayedMonth,
                    onPrevMonth = {
                        val (y, m) = shiftYearMonth(displayedYear, displayedMonth, -1)
                        displayedYear = y
                        displayedMonth = m
                    },
                    onNextMonth = {
                        val (y, m) = shiftYearMonth(displayedYear, displayedMonth, 1)
                        displayedYear = y
                        displayedMonth = m
                    },
                    onFlipBack = flipAction
                )
            }
        }
    }
}

/**
 * Quiet tiny hint placed at the bottom-right corner of the Front plan card.
 */
@Composable
fun FlipCalendarHint(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = "View subscription calendar",
            tint = TextSecondary.copy(alpha = 0.72f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "Tap for calendar",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary.copy(alpha = 0.72f)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SubscriptionCalendarBackFace(
    entryDate: String?,
    expiredDate: String?,
    isActive: Boolean,
    displayedYear: Int,
    displayedMonth: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onFlipBack: () -> Unit
) {
    val gridData = remember(entryDate, expiredDate, displayedYear, displayedMonth, isActive) {
        buildCalendarGridData(
            entryDate = entryDate,
            expiredDate = expiredDate,
            isActive = isActive,
            year = displayedYear,
            month0 = displayedMonth
        )
    }

    val useDarkCard = isActive
    val primaryText = if (useDarkCard) Color.White else TextPrimary
    val mutedText = if (useDarkCard) Color.White.copy(alpha = 0.55f) else TextSecondary
    val outsideDayText = if (useDarkCard) Color.White.copy(alpha = 0.28f) else TextTertiary.copy(alpha = 0.45f)
    val dividerColor = if (useDarkCard) Color.White.copy(alpha = 0.10f) else ExpiredBorder
    val arrowBg = if (useDarkCard) Color.White.copy(alpha = 0.08f) else SurfaceBg

    val shape = RoundedCornerShape(18.dp)
    val cardModifier = if (useDarkCard) {
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(DarkSlateTop, DarkSlateBottom)))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardWhite)
            .border(1.dp, ExpiredBorder, shape)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlipBack
            ),
        shape = shape,
        shadowElevation = if (useDarkCard) 4.dp else 2.dp,
        color = Color.Transparent
    ) {
        Column(
            modifier = cardModifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Row: < Month Year > switcher + close/flip-back icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(arrowBg)
                            .clickable(onClick = onPrevMonth),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = gridData.monthTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = primaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(arrowBg)
                            .clickable(onClick = onNextMonth),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(arrowBg)
                        .clickable(onClick = onFlipBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Flip back to plan details",
                        tint = mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday Header Row (Monday-first: M T W T F S S)
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_HEADERS.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mutedText
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Compact 7-column Month Grid
            val weeks = remember(gridData.cells) { gridData.cells.chunked(7) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        week.forEach { cell ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell.kind != DayKind.EMPTY) {
                                    val cellBg = when (cell.kind) {
                                        DayKind.USED -> if (useDarkCard) UsedFillDark else UsedFillLight
                                        DayKind.REMAINING -> if (useDarkCard) EmeraldSoftDark else EmeraldAccent.copy(alpha = 0.14f)
                                        DayKind.TODAY_IN_PLAN -> if (useDarkCard) UsedFillDark else BrandBlueSoft
                                        else -> Color.Transparent
                                    }

                                    val cellTextColor = when (cell.kind) {
                                        DayKind.USED -> if (useDarkCard) Color.White.copy(alpha = 0.88f) else TextPrimary.copy(alpha = 0.85f)
                                        DayKind.REMAINING -> if (useDarkCard) EmeraldTextDark else Color(0xFF047857)
                                        DayKind.TODAY_IN_PLAN, DayKind.TODAY_OUTSIDE -> if (useDarkCard) Color.White else BrandBlue
                                        DayKind.OUTSIDE, DayKind.EMPTY -> outsideDayText
                                    }

                                    val ringModifier = if (cell.isToday) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = if (useDarkCard) Color.White else BrandBlue,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(cellBg)
                                            .then(ringModifier),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = if (cell.isToday || cell.kind == DayKind.REMAINING) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = cellTextColor,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle hairline divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(dividerColor)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Summary Strip (tabular numerals) + legend dots + flip back cue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                when {
                    !gridData.hasPlanDates -> {
                        Text(
                            text = "No active plan dates",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                color = mutedText
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    gridData.isExpired -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendDot(color = DangerRed)
                            Text(
                                text = if (gridData.expiredDaysAgo > 0) {
                                    "Expired ${gridData.expiredDaysAgo}d ago"
                                } else {
                                    "Expired today"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (useDarkCard) Color(0xFFFCA5A5) else DangerRed,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LegendDot(color = if (useDarkCard) Color.White.copy(alpha = 0.5f) else Color(0xFF94A3B8))
                                Text(
                                    text = "${gridData.usedCount} used",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryText.copy(alpha = 0.9f),
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall.copy(color = mutedText)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LegendDot(color = EmeraldAccent)
                                Text(
                                    text = "${gridData.remainingCount} left",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (useDarkCard) EmeraldTextDark else Color(0xFF047857),
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Tap to flip back",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = mutedText
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Resolves normalized "yyyy-MM-dd" entryDate & expiredDate bounds from DashboardResponse.
 * Mirrors dashboard.php rollover logic safely using java.util.Calendar / SimpleDateFormat.
 */
fun resolvePlanDateRange(dashboard: DashboardResponse): PlanDateRange {
    val todayYmd = currentTodayYmd()

    val activePlan = dashboard.activePlan
    if (activePlan != null) {
        val activePayments = dashboard.recentPayments.mapNotNull { payment ->
            val exp = parseFlexibleDateToYmd(payment.expiredDate) ?: return@mapNotNull null
            if (exp >= todayYmd) {
                val entry = parseFlexibleDateToYmd(payment.entryDate)
                entry to exp
            } else {
                null
            }
        }

        val expiryYmd = activePayments.maxOfOrNull { it.second }
            ?: parseDisplayDateToYmd(activePlan.expiredDateFull)
            ?: parseDisplayDateToYmd(activePlan.nextBillingDate)
            ?: addDaysToYmd(todayYmd, activePlan.daysLeft.coerceAtLeast(0))

        val rawEntryYmd = activePayments.mapNotNull { it.first }.minOrNull()
            ?: run {
                val daysLeft = activePlan.daysLeft.coerceAtLeast(0)
                val progress = activePlan.progress.coerceIn(0, 100)
                val estimatedUsed = when {
                    progress <= 0 -> 0
                    progress >= 100 -> daysLeft.coerceAtLeast(1)
                    else -> ((daysLeft * progress.toDouble()) / (100.0 - progress.toDouble()))
                        .roundToInt()
                        .coerceIn(0, 3650)
                }
                addDaysToYmd(todayYmd, -estimatedUsed)
            }

        val clampedEntryYmd = minOf(rawEntryYmd, todayYmd, expiryYmd)
        return PlanDateRange(
            entryDate = formatYmd(clampedEntryYmd),
            expiredDate = formatYmd(expiryYmd),
            isActive = true
        )
    }

    val lastExpired = dashboard.lastExpiredPlan
    if (lastExpired != null) {
        val latestPayment = dashboard.recentPayments.firstOrNull()
        val expiryYmd = parseDisplayDateToYmd(lastExpired.expiredDateFull)
            ?: latestPayment?.expiredDate?.let(::parseFlexibleDateToYmd)
            ?: todayYmd

        val rawEntry = latestPayment?.entryDate?.let(::parseFlexibleDateToYmd)
        val entryYmd = if (rawEntry != null && rawEntry <= expiryYmd) {
            rawEntry
        } else {
            addDaysToYmd(expiryYmd, -29)
        }

        return PlanDateRange(
            entryDate = formatYmd(entryYmd),
            expiredDate = formatYmd(expiryYmd),
            isActive = false
        )
    }

    return PlanDateRange(
        entryDate = null,
        expiredDate = null,
        isActive = false
    )
}

private fun buildCalendarGridData(
    entryDate: String?,
    expiredDate: String?,
    isActive: Boolean,
    year: Int,
    month0: Int
): CalendarGridData {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month0)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
    val leadingEmpty = (dayOfWeek + 5) % 7 // Mon=0, ..., Sun=6
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val todayYmd = currentTodayYmd()
    val entryYmd = parseYmdToInt(entryDate)
    val expiryYmd = parseYmdToInt(expiredDate)
    val hasPlanDates = entryYmd != null && expiryYmd != null && entryYmd <= expiryYmd

    val cells = ArrayList<CalendarDayCell>(42)
    repeat(leadingEmpty) {
        cells.add(CalendarDayCell(0, DayKind.EMPTY, false))
    }

    for (day in 1..daysInMonth) {
        val dayYmd = year * 10000 + (month0 + 1) * 100 + day
        val isToday = dayYmd == todayYmd
        val inPlan = hasPlanDates && entryYmd != null && expiryYmd != null && dayYmd in entryYmd..expiryYmd
        val kind = when {
            isToday && inPlan -> DayKind.TODAY_IN_PLAN
            isToday -> DayKind.TODAY_OUTSIDE
            inPlan && dayYmd < todayYmd -> DayKind.USED
            inPlan -> DayKind.REMAINING
            else -> DayKind.OUTSIDE
        }
        cells.add(CalendarDayCell(day, kind, isToday))
    }

    val trailingEmpty = (7 - (cells.size % 7)) % 7
    repeat(trailingEmpty) {
        cells.add(CalendarDayCell(0, DayKind.EMPTY, false))
    }

    val isExpired = hasPlanDates && expiryYmd != null && (!isActive || expiryYmd < todayYmd)
    val expiredDaysAgo = if (hasPlanDates && expiryYmd != null && expiryYmd < todayYmd) {
        daysBetweenYmd(expiryYmd, todayYmd).coerceAtLeast(0)
    } else {
        0
    }

    val usedCount = if (hasPlanDates && !isExpired && entryYmd != null && expiryYmd != null) {
        val yesterdayYmd = addDaysToYmd(todayYmd, -1)
        val endUsed = minOf(yesterdayYmd, expiryYmd)
        if (entryYmd <= endUsed) {
            (daysBetweenYmd(entryYmd, endUsed) + 1).coerceAtLeast(0)
        } else {
            0
        }
    } else {
        0
    }

    val remainingCount = if (hasPlanDates && !isExpired && expiryYmd != null) {
        val tomorrowYmd = addDaysToYmd(todayYmd, 1)
        if (expiryYmd >= tomorrowYmd) {
            (daysBetweenYmd(tomorrowYmd, expiryYmd) + 1).coerceAtLeast(0)
        } else {
            0
        }
    } else {
        0
    }

    return CalendarGridData(
        monthTitle = monthTitle,
        cells = cells,
        usedCount = usedCount,
        remainingCount = remainingCount,
        expiredDaysAgo = expiredDaysAgo,
        isExpired = isExpired,
        hasPlanDates = hasPlanDates
    )
}

private fun currentTodayYmd(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) * 10000 +
        (cal.get(Calendar.MONTH) + 1) * 100 +
        cal.get(Calendar.DAY_OF_MONTH)
}

private fun formatYmd(ymd: Int): String {
    val y = ymd / 10000
    val m = (ymd / 100) % 100
    val d = ymd % 100
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
}

private fun parseYmdToInt(raw: String?): Int? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isBlank()) return null
    val dateOnly = trimmed.substringBefore(" ").substringBefore("T")
    val parts = dateOnly.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (y !in 1970..2200 || m !in 1..12 || d !in 1..31) return null
    return y * 10000 + m * 100 + d
}

private fun parseFlexibleDateToYmd(raw: String?): Int? {
    parseYmdToInt(raw)?.let { return it }
    return parseDisplayDateToYmd(raw)
}

private fun parseDisplayDateToYmd(raw: String?): Int? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isBlank() || trimmed.equals("N/A", ignoreCase = true)) return null
    val patterns = listOf(
        "MMM d, yyyy, h:mm a",
        "MMM dd, yyyy, hh:mm a",
        "MMM d, yyyy",
        "MMM dd, yyyy",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = true
            }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) {
            val cal = Calendar.getInstance().apply { time = parsed }
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }
    }
    return null
}

private fun shiftYearMonth(year: Int, month0: Int, delta: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month0)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, delta)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

private fun ymdToUtcNoonMillis(ymd: Int): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(Calendar.YEAR, ymd / 10000)
        set(Calendar.MONTH, ((ymd / 100) % 100) - 1)
        set(Calendar.DAY_OF_MONTH, ymd % 100)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun addDaysToYmd(ymd: Int, days: Int): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = ymdToUtcNoonMillis(ymd)
        add(Calendar.DAY_OF_MONTH, days)
    }
    return cal.get(Calendar.YEAR) * 10000 +
        (cal.get(Calendar.MONTH) + 1) * 100 +
        cal.get(Calendar.DAY_OF_MONTH)
}

private fun daysBetweenYmd(startYmd: Int, endYmd: Int): Int {
    val diffMillis = ymdToUtcNoonMillis(endYmd) - ymdToUtcNoonMillis(startYmd)
    return (diffMillis.toDouble() / 86_400_000.0).roundToInt()
}
