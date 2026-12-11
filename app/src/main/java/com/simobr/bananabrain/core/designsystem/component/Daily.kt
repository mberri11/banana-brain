package com.simobr.bananabrain.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.bananabrain.R
import com.simobr.bananabrain.core.designsystem.modifier.bottomBorder
import com.simobr.bananabrain.core.designsystem.modifier.dashedBorder
import com.simobr.bananabrain.core.designsystem.modifier.rounded
import com.simobr.bananabrain.core.designsystem.theme.BananaColors
import com.simobr.bananabrain.core.designsystem.theme.BananaMotion
import com.simobr.bananabrain.core.designsystem.theme.BananaTheme
import kotlinx.coroutines.delay

/*
 * Daily Bunch pieces (14, 15, 23b), from the specs and design/source BB Screens C. Words come in
 * from strings.xml; numbers from the saved DailyState and its boards.
 */

/**
 * Screen top bar of 14 / 15 / 16 / 20 / 21 / 23b: a plain 48 dp icon box (back or close, 24 dp
 * icon; empty on 16) and the
 * title (Fredoka 600 22), 64 high, 4 dp sides. The status-bar zone above it is the screen's.
 */
@Composable
fun ScreenTopBar(
    title: String,
    @DrawableRes icon: Int?,
    iconDescription: String?,
    onIcon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.topBarGap),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.topBarMinHeight)
            .padding(horizontal = sizes.topBarPaddingH),
    ) {
        if (icon == null) {
            // 16 Records (a tab): the same 48 dp box, empty, so the title sits where it does on 20a / 21.
            Spacer(Modifier.size(sizes.iconButton))
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(sizes.iconButton)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onIcon)
                    .semantics { contentDescription = iconDescription.orEmpty() },
            ) {
                BananaIcon(icon, tint = BananaColors.Ink, size = sizes.icon)
            }
        }
        Text(
            title,
            style = BananaTheme.type.topAppBar,
            color = BananaColors.Ink,
            modifier = Modifier
                .weight(1f)
                .padding(start = sizes.topBarTitlePaddingStart),
        )
    }
}

/** One 14 week dot: its letter ("M"), how it looks and what TalkBack says ("Wednesday, done"). */
@Immutable
data class WeekDotUi(val letter: String, val look: WeekDotLook, val description: String)

/** Completed (pink, ink border, check), today not done yet (dashed ink), or nothing (muted). */
enum class WeekDotLook { Done, Today, Empty }

/**
 * 14 streak card: flame + "Streak: 4 days", then the week, Monday first. Cream, 3 dp ink border,
 * radius 20. Motion: dots fill left → right, 40 ms stagger.
 */
@Composable
fun StreakWeekCard(title: String, dots: List<WeekDotUi>, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    Column(
        verticalArrangement = Arrangement.spacedBy(sizes.streakCardGap),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.streakCardPaddingH + border, vertical = sizes.streakCardPaddingV + border),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sizes.streakHeaderGap),
        ) {
            BananaIcon(R.drawable.ic_streak, tint = BananaColors.Ink, size = sizes.streakIcon)
            Text(title, style = BananaTheme.type.streakTitle, color = BananaColors.Ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.weekDotsGap), modifier = Modifier.fillMaxWidth()) {
            dots.forEachIndexed { i, dot -> WeekDot(dot, index = i, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun WeekDot(dot: WeekDotUi, index: Int, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val circle = rounded(BananaTheme.radii.weekDot)
    val pop = remember { Animatable(if (motion.weekDotFill == 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (motion.weekDotFill == 0) return@LaunchedEffect
        delay(motion.weekDotStagger.toLong() * index)
        pop.animateTo(1f, tween(motion.weekDotFill, easing = BananaMotion.overshoot))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.weekDotLabelGap),
        modifier = modifier.clearAndSetSemantics { contentDescription = dot.description },
    ) {
        val look = when (dot.look) {
            WeekDotLook.Done -> Modifier
                .background(BananaColors.PinkAction, circle)
                .border(BananaTheme.borders.thin, BananaColors.Ink, circle)
            WeekDotLook.Today -> Modifier.dashedBorder(BananaTheme.borders.thin, BananaColors.Ink, circle)
            WeekDotLook.Empty -> Modifier.background(BananaColors.Muted, circle)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizes.weekDot)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .then(look),
        ) {
            if (dot.look == WeekDotLook.Done) BananaIcon(R.drawable.ic_check, tint = BananaColors.Ink, size = sizes.iconSmall)
        }
        Text(dot.letter, style = BananaTheme.type.weekLabel, color = BananaColors.Ink)
    }
}

/** 14 banana rotations, spec matrices: −8°, 6°, −4°, 10°, −12°. */
val DailyIntroBananaRotations: List<Float> = listOf(-8f, 6f, -4f, 10f, -12f)

/**
 * 14 banana row: one hidden banana per board, its N under it, on the jungle card (3 dp border,
 * radius 20). Motion: each banana bobs 4 dp, 1400 ms loop, 120 ms after the one before.
 */
@Composable
fun DailyBananaRow(numbers: List<Int>, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val motion = BananaTheme.motion
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    val bobPx = with(LocalDensity.current) { sizes.bananaBob.toPx() }
    Row(
        horizontalArrangement = Arrangement.SpaceAround,
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Jungle, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.bananaRowPaddingH + border, vertical = sizes.bananaRowPaddingV + border)
            .clearAndSetSemantics {},
    ) {
        numbers.forEachIndexed { i, n ->
            val bob = if (motion.bananaBob == 0) {
                null
            } else {
                rememberInfiniteTransition(label = "bob$i").animateFloat(
                    initialValue = 0f,
                    targetValue = -bobPx,
                    animationSpec = infiniteRepeatable(
                        tween(motion.bananaBob / 2, easing = BananaMotion.standard),
                        RepeatMode.Reverse,
                        initialStartOffset = StartOffset(motion.bananaBobOffset * i),
                    ),
                    label = "bobY$i",
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizes.bananaRowLabelGap),
            ) {
                BananaTile(
                    number = n,
                    state = TileState.Hidden,
                    rotationDegrees = DailyIntroBananaRotations.getOrElse(i) { 0f },
                    modifier = Modifier.graphicsLayer { translationY = bob?.value ?: 0f },
                )
                Text(n.toString(), style = BananaTheme.type.dailyBananaLabel, color = BananaColors.Cream)
            }
        }
    }
}

/** 14 rule row: 22 dp ink icon, 10 dp, the rule (Fredoka 500 16/1.4). */
@Composable
fun RuleRow(@DrawableRes icon: Int, text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    Row(horizontalArrangement = Arrangement.spacedBy(sizes.ruleGap), modifier = modifier.fillMaxWidth()) {
        BananaIcon(icon, tint = BananaColors.Ink, size = sizes.ruleIcon)
        Text(text, style = BananaTheme.type.dailyRule, color = BananaColors.Ink)
    }
}

/** One 15 board row: "5", "Cleared" / "Missed", "5.9 s", check (jungle) or cross (error ink). */
@Immutable
data class BoardRowUi(val n: Int, val label: String, val time: String, val cleared: Boolean)

/**
 * 15 boards card: white, 3 dp ink border, radius 20; one 36 dp row per board with a 1 dp muted
 * line under it. Motion: rows tick in, 80 ms stagger.
 */
@Composable
fun BoardResultsCard(rows: List<BoardRowUi>, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.White, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.boardsCardPaddingH + border, vertical = sizes.boardsCardPaddingV + border),
    ) {
        rows.forEachIndexed { i, row -> BoardResultRow(row, index = i) }
    }
}

@Composable
private fun BoardResultRow(row: BoardRowUi, index: Int) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    val motion = BananaTheme.motion
    val shown = remember { Animatable(if (motion.resultRowIn == 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (motion.resultRowIn == 0) return@LaunchedEffect
        delay(motion.resultRowStagger.toLong() * index)
        shown.animateTo(1f, tween(motion.resultRowIn, easing = BananaMotion.standard))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.boardRowGap),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = shown.value }
            .bottomBorder(sizes.boardRowDivider, BananaColors.Muted)
            .padding(bottom = sizes.boardRowDivider)
            .defaultMinSize(minHeight = sizes.boardRowMinHeight)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            row.n.toString(),
            style = type.boardRowN,
            color = BananaColors.Ink,
            modifier = Modifier
                .width(sizes.boardRowNumberWidth)
                .padding(top = sizes.boardRowNumberTop),
        )
        Text(row.label, style = type.boardRowLabel, color = BananaColors.Ink, modifier = Modifier.weight(1f))
        Text(row.time, style = type.boardRowTime, color = BananaColors.KikiBrown)
        BananaIcon(
            if (row.cleared) R.drawable.ic_check else R.drawable.ic_close,
            tint = if (row.cleared) BananaColors.Jungle else BananaColors.ErrorInk,
            size = sizes.boardRowIcon,
        )
    }
}

/** 15 / 23b label + big value ("Result" over "4/5 · 38.4 s"). */
@Composable
private fun LabelledValue(label: String, value: String, labelColor: Color) {
    Column {
        Text(label, style = BananaTheme.type.resultLabel, color = labelColor)
        Text(
            value,
            style = BananaTheme.type.resultValue,
            color = BananaColors.Ink,
            modifier = Modifier.padding(top = BananaTheme.sizes.resultValueTop),
        )
    }
}

/**
 * 15 result row: the banana "Result" card (fills the row) and the pink "Streak" card with the
 * flame. The streak flips [streakBefore] → [streak], 300 ms overshoot, after the rows tick in.
 */
@Composable
fun ResultAndStreak(
    resultLabel: String,
    result: String,
    streakLabel: String,
    streak: Int,
    streakBefore: Int,
    streakDescription: String,
    modifier: Modifier = Modifier,
) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    Row(horizontalArrangement = Arrangement.spacedBy(sizes.resultCardsGap), modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .weight(1f)
                .background(BananaColors.Banana, shape)
                .border(border, BananaColors.Ink, shape)
                .padding(horizontal = sizes.resultCardPaddingH + border, vertical = sizes.resultCardPaddingV + border)
                .semantics(mergeDescendants = true) {},
        ) {
            LabelledValue(resultLabel, result, BananaColors.Ink)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(BananaColors.PinkAction, shape)
                .border(border, BananaColors.Ink, shape)
                .padding(horizontal = sizes.resultCardPaddingH + border, vertical = sizes.resultCardPaddingV + border)
                .clearAndSetSemantics { contentDescription = streakDescription },
        ) {
            Text(streakLabel, style = BananaTheme.type.resultLabel, color = BananaColors.Ink)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizes.resultStreakGap),
                modifier = Modifier.padding(top = sizes.resultValueTop),
            ) {
                BananaIcon(R.drawable.ic_streak, tint = BananaColors.Ink, size = sizes.resultStreakIcon)
                FlipNumber(from = streakBefore, to = streak)
            }
        }
    }
}

/** The streak number flipping [from] → [to]: the old one folds away, the new one springs in (overshoot). */
@Composable
private fun FlipNumber(from: Int, to: Int) {
    val motion = BananaTheme.motion
    val rows = BananaMotion.RESULT_ROW_STAGGER_MS.toLong() * FLIP_AFTER_ROWS
    val flip = remember { Animatable(if (motion.streakFlip == 0 || from == to) 1f else 0f) }
    LaunchedEffect(from, to) {
        if (flip.value == 1f) return@LaunchedEffect
        delay(rows)
        flip.animateTo(1f, tween(motion.streakFlip, easing = BananaMotion.overshoot))
    }
    val style = BananaTheme.type.resultValue
    Box {
        // First half: the old number turns away (rotationX 0 → 90); second half: the new one turns in.
        val t = flip.value
        if (t < HALF) {
            Text(from.toString(), style = style, color = BananaColors.Ink, modifier = Modifier.graphicsLayer { rotationX = t / HALF * QUARTER_TURN })
        } else {
            Text(to.toString(), style = style, color = BananaColors.Ink, modifier = Modifier.graphicsLayer { rotationX = (1f - t) / HALF * QUARTER_TURN })
        }
    }
}

private const val HALF = 0.5f
private const val QUARTER_TURN = 90f

/** The streak flips once the 5 board rows have ticked in. */
private const val FLIP_AFTER_ROWS = 5

/** 15 "+3 [peel] for finishing". */
@Composable
fun FinishReward(amount: String, text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.finishGap),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(amount, style = type.finishLine, color = BananaColors.Ink)
        BananaArt(R.drawable.peel_coin, Modifier.size(sizes.finishPeel))
        Text(text, style = type.finishLine, color = BananaColors.Ink)
    }
}

/**
 * 23b "Today" card: "Today" over "4/5 · 38.4 s", and the pink "5 days" streak chip on the right
 * (cream, 3 dp ink border, radius 20; the chip wraps under the value when there is no room).
 * [streak] null: no chip (no streak running).
 */
@Composable
fun TodayCard(label: String, value: String, streak: String?, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thick
    val shape = rounded(BananaTheme.radii.card)
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(sizes.todayCardGap),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.Cream, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.todayCardPaddingH + border, vertical = sizes.todayCardPaddingV + border)
            .semantics(mergeDescendants = true) {},
    ) {
        LabelledValue(label, value, BananaColors.KikiBrown)
        if (streak != null) StreakChip(streak)
    }
}

/** 23b "5 days": pink, 2 dp ink border, radius 14, flame 20. */
@Composable
fun StreakChip(text: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val border = BananaTheme.borders.thin
    val shape = rounded(BananaTheme.radii.dailyChip)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.streakChipGap),
        modifier = modifier
            .background(BananaColors.PinkAction, shape)
            .border(border, BananaColors.Ink, shape)
            .padding(horizontal = sizes.streakChipPaddingH + border, vertical = sizes.streakChipPaddingV + border),
    ) {
        BananaIcon(R.drawable.ic_streak, tint = BananaColors.Ink, size = sizes.streakChipIcon)
        Text(text, style = BananaTheme.type.streakChip, color = BananaColors.Ink)
    }
}

/** 23b "Next bunch in" / "9 h 12 m" / "New boards at midnight, your time." on white, radius 18. */
@Composable
fun NextBunchCard(label: String, countdown: String, note: String, modifier: Modifier = Modifier) {
    val sizes = BananaTheme.sizes
    val type = BananaTheme.type
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.nextCardGap),
        modifier = modifier
            .fillMaxWidth()
            .background(BananaColors.White, rounded(BananaTheme.radii.nextCard))
            .padding(sizes.nextCardPadding)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(label, style = type.nextLabel, color = BananaColors.KikiBrown, textAlign = TextAlign.Center)
        Text(
            countdown,
            style = type.countdown,
            color = BananaColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = sizes.resultValueTop),
        )
        Text(note, style = type.nextNote, color = BananaColors.KikiBrown, textAlign = TextAlign.Center)
    }
}
