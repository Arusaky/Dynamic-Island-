package com.akira.island.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo

internal val LocalCompactSettings = staticCompositionLocalOf { false }

@Composable
fun IslandSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        thumbContent = if (LocalCompactSettings.current) null else ({
            Icon(
                if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        }),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Ui.OnPrimary,
            checkedTrackColor = Ui.Primary,
            checkedIconColor = Ui.Primary,
            checkedBorderColor = Ui.Primary,
            uncheckedThumbColor = Ui.Outline,
            uncheckedTrackColor = Ui.Bg,
            uncheckedBorderColor = Ui.Outline,
            uncheckedIconColor = Ui.Bg,
        ),
    )
}

/** Nested settings use flat rows. The live sample stays pinned when there is room to scroll below it. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    preview: (@Composable () -> Unit)? = null,
    bottomSpace: Dp = if (onBack == null) 130.dp else 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val compact = onBack != null
    val scroll = rememberScrollState()
    CompositionLocalProvider(LocalCompactSettings provides compact) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pinPreview = preview != null && (!compact ||
                maxWidth >= 320.dp && maxHeight >= 520.dp && LocalDensity.current.fontScale <= 1.5f)
            Column(
                Modifier.fillMaxSize()
                    .then(if (pinPreview) Modifier else Modifier.verticalScroll(scroll))
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(if (compact) 6.dp else 14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconAction(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад", "Back"), onBack)
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        title,
                        color = Ui.Text,
                        fontSize = if (compact) 23.sp else 28.sp,
                        lineHeight = if (compact) 28.sp else 30.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (action != null) {
                        Spacer(Modifier.width(8.dp))
                        action()
                    }
                }
                if (subtitle != null) {
                    Text(
                        subtitle,
                        color = if (compact) Ui.Sub else Ui.Sub.copy(alpha = 0.6f),
                        fontSize = if (compact) 13.sp else 14.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        textAlign = if (compact) TextAlign.Start else TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
                if (preview != null) {
                    preview()
                    Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                }
                Column(
                    if (pinPreview) Modifier.weight(1f).verticalScroll(scroll) else Modifier,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
                ) {
                    content()
                    Spacer(Modifier.height(bottomSpace))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    }
}

@Composable
fun PillAction(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(Ui.IconBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(text, color = Ui.Text.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionHeader(text: String, trailing: (@Composable () -> Unit)? = null) {
    val compact = LocalCompactSettings.current
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = if (compact) 10.dp else 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Ui.Primary, fontSize = if (compact) 13.sp else 16.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Short, related choices share an underline and keep full touch targets. */
@Composable
internal fun <T> SettingsTabs(values: List<T>, selected: T, title: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup()) {
        values.forEach { value ->
            val active = value == selected
            Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                .drawBehind {
                    val thickness = (if (active) 2.dp else 1.dp).toPx()
                    val y = size.height - thickness / 2f
                    drawLine(if (active) Ui.Primary else Ui.Divider, Offset(0f, y), Offset(size.width, y), thickness)
                }
                .selectable(active, role = Role.Tab, onClick = { onSelect(value) })
                .padding(horizontal = 5.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(title(value), color = if (active) Ui.Primary else Ui.Sub, textAlign = TextAlign.Center,
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

/** Отдельная карточка с иконкой в подложке и переключателем (экран карточек и событий). */
@Composable
fun ToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    color: Color? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(28.dp))
            .background(Ui.Card)
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(color ?: Ui.IconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (color != null) Color.White else Ui.Text, modifier = Modifier.size(if (color != null) 28.dp else 24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ui.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp)
            if (subtitle != null) Text(subtitle, color = Ui.Sub, fontSize = 14.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        VerticalDivider(Modifier.height(36.dp), thickness = 2.dp, color = Ui.Divider)
        Spacer(Modifier.width(14.dp))
        IslandSwitch(checked, onChange, enabled)
    }
}

enum class Pos { Single, First, Middle, Last }

fun posOf(index: Int, count: Int): Pos = when {
    count == 1 -> Pos.Single
    index == 0 -> Pos.First
    index == count - 1 -> Pos.Last
    else -> Pos.Middle
}

private fun Pos.shape(): Shape = when (this) {
    Pos.Single -> RoundedCornerShape(28.dp)
    Pos.First -> RoundedCornerShape(28.dp, 28.dp, 6.dp, 6.dp)
    Pos.Middle -> RoundedCornerShape(6.dp)
    Pos.Last -> RoundedCornerShape(6.dp, 6.dp, 28.dp, 28.dp)
}

private fun Modifier.settingsRow(pos: Pos, compact: Boolean, inset: Dp = 40.dp): Modifier {
    if (!compact) return clip(pos.shape()).background(Ui.Card)
    if (pos == Pos.Single || pos == Pos.Last) return this
    return drawBehind {
        val divider = 1.dp.toPx()
        val start = inset.toPx().coerceAtMost(size.width)
        val y = size.height - divider / 2
        val from = if (layoutDirection == LayoutDirection.Ltr) start else 0f
        val to = if (layoutDirection == LayoutDirection.Ltr) size.width else size.width - start
        drawLine(Ui.Divider.copy(alpha = 0.55f), Offset(from, y), Offset(to, y), divider)
    }
}

@Composable
fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(if (LocalCompactSettings.current) 0.dp else 3.dp), content = content)
}

@Composable
fun ItemIcon(icon: ImageVector, color: Color?, size: Dp = 36.dp) {
    if (LocalCompactSettings.current) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color?.let { lerp(it, Ui.Text, 0.25f) } ?: Ui.Sub, modifier = Modifier.size(20.dp))
        }
    } else if (color == null) {
        Icon(icon, null, tint = Ui.Text, modifier = Modifier.size(26.dp))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupItem(
    pos: Pos,
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    color: Color? = null,
    badge: String? = null,
    newFeatures: Set<NewFeature> = emptySet(),
    onClick: (() -> Unit)? = null,
    checked: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val compact = LocalCompactSettings.current
    val action = when {
        onClick == null -> Modifier
        checked != null -> Modifier.toggleable(checked, role = Role.Switch, onValueChange = { onClick() })
        else -> Modifier.clickable(onClick = onClick)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .settingsRow(pos, compact)
            .then(action)
            .heightIn(min = if (compact) 52.dp else 0.dp)
            .padding(horizontal = if (compact) 4.dp else 20.dp, vertical = if (compact) 7.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(icon, color)
        Spacer(Modifier.width(if (compact) 8.dp else if (color != null) 16.dp else 22.dp))
        Column(Modifier.weight(1f)) {
            // Метка переносится на следующую строку целиком, а название не разрывается
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, color = Ui.Text, fontSize = if (compact) 15.sp else 17.sp,
                    fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold, lineHeight = if (compact) 19.sp else 21.sp,
                    modifier = Modifier.align(Alignment.CenterVertically))
                if (badge != null) Badge(badge, Modifier.align(Alignment.CenterVertically))
                NewFeatureDot(newFeatures, Modifier.align(Alignment.CenterVertically))
            }
            if (subtitle != null) Text(subtitle, color = Ui.Sub, fontSize = if (compact) 13.sp else 15.sp,
                lineHeight = if (compact) 17.sp else 19.sp)
        }
        if (trailing != null) {
            Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
            trailing()
        }
    }
}

/** Строка списка со своим значком слева (например, значком приложения) вместо векторного. */
@Composable
fun GroupRow(
    pos: Pos,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val compact = LocalCompactSettings.current
    Row(
        Modifier
            .fillMaxWidth()
            .settingsRow(pos, compact)
            .clickable(onClick = onClick)
            .heightIn(min = if (compact) 52.dp else 0.dp)
            .padding(horizontal = if (compact) 4.dp else 20.dp, vertical = if (compact) 7.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(if (compact) 8.dp else 16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ui.Text, fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold, lineHeight = if (compact) 19.sp else 21.sp)
            if (subtitle != null) Text(subtitle, color = Ui.Sub, fontSize = if (compact) 13.sp else 15.sp,
                lineHeight = if (compact) 17.sp else 19.sp)
        }
    }
}

@Composable
fun GroupToggle(
    pos: Pos,
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    color: Color? = null,
    badge: String? = null,
    newFeature: NewFeature? = null,
    newFeatures: Set<NewFeature> = setOfNotNull(newFeature),
    onChange: (Boolean) -> Unit,
) {
    val change: (Boolean) -> Unit = {
        newFeature?.let(SettingsRepo.featureDiscovery::acknowledge)
        onChange(it)
    }
    val compact = LocalCompactSettings.current
    GroupItem(pos, icon, title, subtitle, color = color, badge = badge, newFeatures = newFeatures,
        onClick = { change(!checked) }, checked = checked.takeIf { compact }) {
        IslandSwitch(checked, if (compact) null else change)
    }
}

@Composable
internal fun NewFeatureDot(
    features: Set<NewFeature>,
    modifier: Modifier = Modifier,
    color: Color = Tile.Orange,
) {
    if (features.isEmpty()) return
    val seen by SettingsRepo.featureDiscovery.seen.collectAsState()
    if (features.any { it.name !in seen }) {
        val label = tr("Новое", "New")
        Box(modifier.size(7.dp).background(color, CircleShape).semantics { contentDescription = label })
    }
}

/** Маленькая метка рядом с названием, например «Экспериментальный». */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, color: Color = Tile.Orange, maxLines: Int = 1) {
    Text(
        text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 14.sp,
        maxLines = maxLines,
        modifier = modifier.clip(CircleShape).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Круглая кнопка со значком в шапке страницы — в пару к кнопке «Назад», не отнимает место у заголовка. */
@Composable
fun IconAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    val compact = LocalCompactSettings.current
    Box(
        Modifier.size(48.dp)
            .then(if (compact) Modifier else Modifier.clip(CircleShape).background(Ui.Card))
            .clickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = Ui.Text, modifier = Modifier.size(if (compact) 22.dp else 24.dp))
    }
}

@Composable
fun GroupSlider(
    pos: Pos,
    icon: ImageVector,
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    label: String,
    steps: Int = 0,
    color: Color? = null,
    onChange: (Float) -> Unit,
) {
    val compact = LocalCompactSettings.current
    Column(
        Modifier
            .fillMaxWidth()
            .settingsRow(pos, compact)
            .padding(start = if (compact) 4.dp else 20.dp, end = if (compact) 4.dp else 20.dp,
                top = if (compact) 8.dp else 16.dp, bottom = if (compact) 0.dp else 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(icon, color)
            Spacer(Modifier.width(if (compact) 8.dp else if (color != null) 16.dp else 22.dp))
            Text(title, color = Ui.Text, fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(label, color = Ui.Sub, fontSize = if (compact) 13.sp else 15.sp)
        }
        Slider(
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = label
            },
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Ui.Primary,
                activeTrackColor = Ui.Primary,
                inactiveTrackColor = Ui.IconBg,
            ),
        )
    }
}

/** Строка с ползунком и кнопками ±1 по краям — для точной подгонки размеров. */
@Composable
fun GroupStepSlider(
    pos: Pos,
    icon: ImageVector,
    title: String,
    value: Int,
    range: IntRange,
    action: Pair<String, () -> Unit>? = null,
    color: Color? = null,
    newFeature: NewFeature? = null,
    onChange: (Int) -> Unit,
) {
    val compact = LocalCompactSettings.current
    val valueLabel = formatDp(value / 10f) + " dp"
    val view = androidx.compose.ui.platform.LocalView.current
    fun tick() = view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
    fun acknowledge() {
        newFeature?.let(SettingsRepo.featureDiscovery::acknowledge)
    }
    fun change(value: Int) {
        acknowledge()
        onChange(value)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .settingsRow(pos, compact)
            .padding(start = if (compact) 4.dp else 20.dp, end = if (compact) 4.dp else 14.dp,
                top = if (compact) 8.dp else 16.dp, bottom = if (compact) 0.dp else 8.dp),
    ) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(icon, color)
            Spacer(Modifier.width(if (compact) 8.dp else if (color != null) 16.dp else 22.dp))
            Text(title, color = Ui.Text, fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = if (compact) FontWeight.Medium else FontWeight.SemiBold, modifier = Modifier.weight(1f))
            NewFeatureDot(setOfNotNull(newFeature), Modifier.padding(horizontal = 8.dp))
            if (action != null) {
                Box(Modifier.heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { tick(); acknowledge(); action.second() }
                    .padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Text(action.first, color = Ui.Primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(valueLabel, color = Ui.Sub, fontSize = if (compact) 13.sp else 14.sp,
                modifier = Modifier.padding(start = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(Icons.Rounded.Remove, trf("{0}: уменьшить", "{0}: decrease", title)) {
                tick()
                change((value - 1).coerceAtLeast(range.first))
            }
            Slider(
                value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
                onValueChange = { v ->
                    val next = Math.round(v)
                    if (next != value) change(next)
                },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Ui.Primary,
                    activeTrackColor = Ui.Primary,
                    inactiveTrackColor = Ui.IconBg,
                ),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).semantics {
                    contentDescription = title
                    stateDescription = valueLabel
                },
            )
            StepButton(Icons.Rounded.Add, trf("{0}: увеличить", "{0}: increase", title)) {
                tick()
                change((value + 1).coerceAtMost(range.last))
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val compact = LocalCompactSettings.current
    Box(
        Modifier.size(if (compact) 48.dp else 36.dp)
            .then(if (compact) Modifier else Modifier.clip(CircleShape).background(Ui.IconBg))
            .clickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (compact) Ui.Primary else Ui.Text, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    optionFeature: (T) -> NewFeature? = { null },
    optionBadge: (T) -> String? = { null },
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ui.Card,
        titleContentColor = Ui.Text,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                options.forEach { o ->
                    val feature = optionFeature(o)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(o == selected, role = Role.RadioButton, onClick = {
                                feature?.let(SettingsRepo.featureDiscovery::acknowledge)
                                onPick(o)
                                onDismiss()
                            })
                            .heightIn(min = 48.dp)
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = o == selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = Ui.Primary, unselectedColor = Ui.Outline),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label(o), color = Ui.Text, fontSize = 16.sp)
                            optionBadge(o)?.let { Badge(it, maxLines = Int.MAX_VALUE) }
                        }
                        NewFeatureDot(setOfNotNull(feature), Modifier.padding(horizontal = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть", "Close"), color = Ui.Primary) } },
    )
}

internal fun formatDp(value: Float): String = java.text.NumberFormat.getNumberInstance(com.akira.island.core.Lang.locale).apply {
    maximumFractionDigits = 1
}.format(value)
